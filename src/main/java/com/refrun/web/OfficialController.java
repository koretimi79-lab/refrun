package com.refrun.web;

import com.refrun.service.OfficialService;
import com.refrun.web.dto.Requests.CreateOfficial;
import com.refrun.web.dto.Responses.OfficialResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/officials")
@Tag(name = "Officials")
public class OfficialController {
    private final OfficialService officialService;

    public OfficialController(OfficialService officialService) {
        this.officialService = officialService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add an official")
    public OfficialResponse create(@Valid @RequestBody CreateOfficial request) {
        return officialService.create(request);
    }

    @GetMapping
    @Operation(summary = "List officials")
    public List<OfficialResponse> list() {
        return officialService.list();
    }
}
