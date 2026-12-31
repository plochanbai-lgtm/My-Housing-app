package com.lochan.housing.controller;

import com.lochan.housing.model.CountryConfig;
import com.lochan.housing.service.CountryCatalogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/countries")
@CrossOrigin(origins = "*")
public class CountryController {

    private final CountryCatalogService countryCatalogService;

    public CountryController(CountryCatalogService countryCatalogService) {
        this.countryCatalogService = countryCatalogService;
    }

    @GetMapping
    public List<CountryConfig> listAllCountries() {
        return countryCatalogService.getAllCountries();
    }

    @GetMapping("/{code}")
    public ResponseEntity<CountryConfig> getCountry(@PathVariable String code) {
        return countryCatalogService.getByCode(code)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
