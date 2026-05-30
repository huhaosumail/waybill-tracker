package com.ximalaya.waybill.entity;

public enum WaybillStatus {
    PICKED_UP("已揽收"),
    IN_TRANSIT("运输中"),
    DELIVERED("已签收");

    private final String label;

    WaybillStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
