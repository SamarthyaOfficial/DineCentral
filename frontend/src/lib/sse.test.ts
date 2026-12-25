import { afterEach, describe, expect, it, vi } from 'vitest'
import { createSseParser, openEventStream, type SseMessage } from './sse'

function collect() {
  const messages: SseMessage[] = []
  return { messages, parse: createSseParser((m) => messages.push(m)) }
}

describe('createSseParser', () => {
  it('reads an event with its name and data', () => {
    const { messages, parse } = collect()
    parse('event: order-changed\ndata: {"orderId":5}\n\n')
    expect(messages).toEqual([{ event: 'order-changed', data: '{"orderId":5}' }])
  })

  it('copes with a message split across network chunks, even mid-line', () => {
    const { messages, parse } = collect()
    parse('event: order-cha')
    parse('nged\ndata: {"a"')
    parse(':1}\n')
    expect(messages).toHaveLength(0) // not finished yet
    parse('\n')
    expect(messages).toEqual([{ event: 'order-changed', data: '{"a":1}' }])
  })

  it('ignores heartbeat comments and handles Windows line endings', () => {
    const { messages, parse } = collect()
    parse(': keepalive\r\n\r\nevent: ready\r\ndata: {}\r\n\r\n')
    expect(messages).toEqual([{ event: 'ready', data: '{}' }])
  })

  it('joins multi-line data and defaults the event name to "message"', () => {
    const { messages, parse } = collect()
    parse('data: line one\ndata: line two\n\n')
    expect(messages).toEqual([{ event: 'message', data: 'line one\nline two' }])
  })

  it('delivers several messages from one chunk, in order', () => {
    const { messages, parse } = collect()
    parse('event: a\ndata: 1\n\nevent: b\ndata: 2\n\n')
    expect(messages.map((m) => m.event)).toEqual(['a', 'b'])
  })
})

describe('openEventStream', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
    localStorage.clear()
  })

  function streamOf(text: string): Response {
    const body = new ReadableStream({
      start(controller) {
        controller.enqueue(new TextEncoder().encode(text))
        controller.close()
      },
    })
    return new Response(body, { status: 200, headers: { 'Content-Type': 'text/event-stream' } })
  }

  it('sends the login token as a header and delivers messages', async () => {
    localStorage.setItem('dinecentral.auth', JSON.stringify({ token: 'tok123', user: { id: 1 } }))
    const fetchSpy = vi.fn().mockResolvedValue(streamOf('event: order-changed\ndata: {}\n\n'))
    vi.stubGlobal('fetch', fetchSpy)
    const got: SseMessage[] = []
    const opened = vi.fn()

    const stop = openEventStream('/api/kitchen/stream', { onMessage: (m) => got.push(m), onOpen: opened })
    await vi.waitFor(() => expect(got).toHaveLength(1))
    stop()

    expect(opened).toHaveBeenCalled()
    expect((fetchSpy.mock.calls[0][1] as RequestInit).headers).toMatchObject({ Authorization: 'Bearer tok123', Accept: 'text/event-stream' })
  })

  it('gives up (does not retry forever) when the server says forbidden', async () => {
    const fetchSpy = vi.fn().mockResolvedValue(new Response('', { status: 403 }))
    vi.stubGlobal('fetch', fetchSpy)
    const closed = vi.fn()

    openEventStream('/api/kitchen/stream', { onMessage: () => {}, onClose: closed })
    await vi.waitFor(() => expect(closed).toHaveBeenCalled())
    await new Promise((r) => setTimeout(r, 50))
    expect(fetchSpy).toHaveBeenCalledTimes(1)
  })
})
