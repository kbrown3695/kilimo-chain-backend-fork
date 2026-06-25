package com.kilimochain.api.controller;

import com.kilimochain.api.service.UssdService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ussd")
@RequiredArgsConstructor
public class UssdController {

    private final UssdService ussdService;

    @PostMapping(
            consumes = "application/x-www-form-urlencoded",
            produces = "text/plain"
    )
    public String handleUssdRequest(
            @RequestParam String sessionId,
            @RequestParam String serviceCode,
            @RequestParam String msisdn,
            @RequestParam(defaultValue = "") String input
    ) {
        return ussdService.processRequest(sessionId, serviceCode, msisdn, input);
    }
}
