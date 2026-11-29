package com.farm.model;

import java.time.LocalDateTime;

public class FeedIssueRecord {
    private LocalDateTime issuedAt;
    private String zoneName;
    private String itemName;
    private double quantity;
    private String unit;
    private String recordedBy;

    public FeedIssueRecord(LocalDateTime issuedAt, String zoneName, String itemName,
                           double quantity, String unit, String recordedBy) {
        this.issuedAt = issuedAt;
        this.zoneName = zoneName;
        this.itemName = itemName;
        this.quantity = quantity;
        this.unit = unit;
        this.recordedBy = recordedBy;
    }

    public LocalDateTime getIssuedAt() { return issuedAt; }
    public String getZoneName() { return zoneName; }
    public String getItemName() { return itemName; }
    public double getQuantity() { return quantity; }
    public String getUnit() { return unit; }
    public String getRecordedBy() { return recordedBy; }
}
