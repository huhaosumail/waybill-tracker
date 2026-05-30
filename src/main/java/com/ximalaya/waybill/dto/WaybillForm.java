package com.ximalaya.waybill.dto;

import com.ximalaya.waybill.entity.WaybillStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;

public class WaybillForm {

    private Long id;

    @NotBlank(message = "运单号不能为空")
    private String trackingNo;

    @NotBlank(message = "寄件人不能为空")
    private String senderName;

    @NotBlank(message = "寄件人电话不能为空")
    private String senderPhone;

    @NotBlank(message = "收件人不能为空")
    private String receiverName;

    @NotBlank(message = "收件人电话不能为空")
    private String receiverPhone;

    @NotBlank(message = "始发地不能为空")
    private String origin;

    @NotBlank(message = "目的地不能为空")
    private String destination;

    @NotNull(message = "状态不能为空")
    private WaybillStatus status = WaybillStatus.PICKED_UP;

    private List<TrackingNodeForm> nodes = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTrackingNo() {
        return trackingNo;
    }

    public void setTrackingNo(String trackingNo) {
        this.trackingNo = trackingNo;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderPhone() {
        return senderPhone;
    }

    public void setSenderPhone(String senderPhone) {
        this.senderPhone = senderPhone;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public String getReceiverPhone() {
        return receiverPhone;
    }

    public void setReceiverPhone(String receiverPhone) {
        this.receiverPhone = receiverPhone;
    }

    public String getOrigin() {
        return origin;
    }

    public void setOrigin(String origin) {
        this.origin = origin;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public WaybillStatus getStatus() {
        return status;
    }

    public void setStatus(WaybillStatus status) {
        this.status = status;
    }

    public List<TrackingNodeForm> getNodes() {
        return nodes;
    }

    public void setNodes(List<TrackingNodeForm> nodes) {
        this.nodes = nodes;
    }
}
