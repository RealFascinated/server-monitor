package cc.fascinated.monitor.common.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Root endpoint that identifies the API. */
@RestController
@RequestMapping(value = "/")
public class IndexController {

    /** Returns a fixed greeting so a plain GET shows the API is up. */
    @GetMapping(value = "/")
    public IndexResponse index() {
        return new IndexResponse("Monitor API!");
    }
}
