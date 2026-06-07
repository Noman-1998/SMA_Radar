package com.smaradar.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScanFilterRequest {
    private boolean include4h;
    private boolean includeDaily;
    private boolean includeWeekly;
    private boolean includeMonthly;
    private boolean includeAll;
    private String search;
    private String sortBy;
    private String sortDir;
}
