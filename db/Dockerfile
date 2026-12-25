# Postgres 16 (same Alpine-based image as before, so existing data files and text sorting stay
# compatible) plus the pgvector extension, compiled from source.
#
# Two stages: the first has compilers and builds the extension; the second is the plain
# Postgres image with just the three built files copied in.

FROM postgres:16-alpine AS build
RUN apk add --no-cache build-base git
# with_llvm=no skips optional JIT bitcode (needs a matching LLVM toolchain; not needed here)
RUN git clone --branch v0.8.0 --depth 1 https://github.com/pgvector/pgvector.git /pgvector \
    && cd /pgvector \
    && make with_llvm=no \
    && make with_llvm=no install

FROM postgres:16-alpine
COPY --from=build /usr/local/lib/postgresql/vector.so /usr/local/lib/postgresql/vector.so
COPY --from=build /usr/local/share/postgresql/extension/vector* /usr/local/share/postgresql/extension/
