package com.ksheera.delivery;

import com.ksheera.config.AppProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public info about the dairy farm, used by the storefront's "locate us" map. */
@RestController
@RequestMapping("/farm")
public class FarmController {

    private final AppProperties props;

    public FarmController(AppProperties props) {
        this.props = props;
    }

    public record FarmInfo(String name, double latitude, double longitude, String address) {}

    @GetMapping
    public FarmInfo info() {
        var farm = props.farm();
        return new FarmInfo(farm.name(), farm.latitude(), farm.longitude(), farm.address());
    }
}
