package com.smaradar.controller;

import com.smaradar.dto.CoinDataDto;
import com.smaradar.service.CryptoScannerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@Slf4j
public class MainController {

    private final CryptoScannerService cryptoScannerService;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("MMM dd, HH:mm");

    @GetMapping("/")
    public String index(
            @RequestParam(required = false, defaultValue = "false") boolean bearWeekly,
            @RequestParam(required = false, defaultValue = "false") boolean bearDaily,
            @RequestParam(required = false, defaultValue = "false") boolean bearH4,
            @RequestParam(required = false, defaultValue = "false") boolean bullWeekly,
            @RequestParam(required = false, defaultValue = "false") boolean bullDaily,
            @RequestParam(required = false, defaultValue = "false") boolean bullH4,
            Model model) {

        List<CoinDataDto> allCoins = cryptoScannerService.getAllCoins();

        // Apply filters
        List<CoinDataDto> filtered = allCoins.stream()
                .filter(c -> !bearWeekly || c.isBelowSmaWeekly())
                .filter(c -> !bearDaily  || c.isBelowSmaDaily())
                .filter(c -> !bearH4     || c.isBelowSma4h())
                .filter(c -> !bullWeekly || !c.isBelowSmaWeekly())
                .filter(c -> !bullDaily  || !c.isBelowSmaDaily())
                .filter(c -> !bullH4     || !c.isBelowSma4h())
                .toList();

        // Pre-compute row CSS class in controller — avoids complex Thymeleaf ternaries
        Map<Long, String> rowClasses = new LinkedHashMap<>();
        for (CoinDataDto c : filtered) {
            String css;
            if (c.isBelowSma4h() && c.isBelowSmaDaily() && c.isBelowSmaWeekly()) {
                css = "row-all-below";
            } else if (!c.isBelowSma4h() && !c.isBelowSmaDaily() && !c.isBelowSmaWeekly()) {
                css = "row-all-above";
            } else {
                css = "row-mixed";
            }
            rowClasses.put(c.getId(), css);
        }

        model.addAttribute("coins", filtered);
        model.addAttribute("rowClasses", rowClasses);
        model.addAttribute("totalCoins", filtered.size());

        model.addAttribute("bearWeekly", bearWeekly);
        model.addAttribute("bearDaily",  bearDaily);
        model.addAttribute("bearH4",     bearH4);
        model.addAttribute("bullWeekly", bullWeekly);
        model.addAttribute("bullDaily",  bullDaily);
        model.addAttribute("bullH4",     bullH4);

        model.addAttribute("dataSource",    cryptoScannerService.getLastDataSource());
        model.addAttribute("lastRefreshed", LocalDateTime.now().format(FORMATTER));

        model.addAttribute("below4hCount",     allCoins.stream().filter(CoinDataDto::isBelowSma4h).count());
        model.addAttribute("belowDailyCount",  allCoins.stream().filter(CoinDataDto::isBelowSmaDaily).count());
        model.addAttribute("belowWeeklyCount", allCoins.stream().filter(CoinDataDto::isBelowSmaWeekly).count());
        model.addAttribute("above4hCount",     allCoins.stream().filter(c -> !c.isBelowSma4h()).count());
        model.addAttribute("aboveDailyCount",  allCoins.stream().filter(c -> !c.isBelowSmaDaily()).count());
        model.addAttribute("aboveWeeklyCount", allCoins.stream().filter(c -> !c.isBelowSmaWeekly()).count());

        return "index";
    }
}