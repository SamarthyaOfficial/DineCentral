package com.dinecentral.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CONTROLLER: the HTTP layer. It maps URLs to Java methods and returns objects that
 * Spring converts to JSON. No business logic here; it delegates to the service.
 *
 * @RestController = @Controller + @ResponseBody (return values become the response body).
 * @RequestMapping("/api") puts every endpoint in this class under /api.
 */
@RestController
@RequestMapping("/api")
public class HelloController {

    private final HelloService helloService;

    public HelloController(HelloService helloService) {
        this.helloService = helloService;
    }

    @GetMapping("/hello") // GET /api/hello
    public HelloResponse hello() {
        return helloService.hello();
    }
}
