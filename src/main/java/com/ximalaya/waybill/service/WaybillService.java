package com.ximalaya.waybill.service;

import com.ximalaya.waybill.dto.TrackingNodeForm;
import com.ximalaya.waybill.dto.WaybillForm;
import com.ximalaya.waybill.entity.TrackingNode;
import com.ximalaya.waybill.entity.Waybill;
import com.ximalaya.waybill.repository.WaybillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class WaybillService {

    private final WaybillRepository waybillRepository;

    public WaybillService(WaybillRepository waybillRepository) {
        this.waybillRepository = waybillRepository;
    }

    public Optional<Waybill> findByTrackingNo(String trackingNo) {
        if (trackingNo == null || trackingNo.isBlank()) {
            return Optional.empty();
        }
        return waybillRepository.findByTrackingNo(trackingNo.trim());
    }

    public List<Waybill> findAll() {
        return waybillRepository.findAllWithNodes();
    }

    public Optional<Waybill> findById(Long id) {
        return waybillRepository.findByIdWithNodes(id);
    }

    @Transactional
    public Waybill save(WaybillForm form) {
        validateTrackingNoUnique(form);

        Waybill waybill = form.getId() != null
                ? waybillRepository.findById(form.getId()).orElse(new Waybill())
                : new Waybill();

        waybill.setTrackingNo(form.getTrackingNo().trim());
        waybill.setSenderName(form.getSenderName().trim());
        waybill.setSenderPhone(form.getSenderPhone().trim());
        waybill.setReceiverName(form.getReceiverName().trim());
        waybill.setReceiverPhone(form.getReceiverPhone().trim());
        waybill.setOrigin(form.getOrigin().trim());
        waybill.setDestination(form.getDestination().trim());
        waybill.setStatus(form.getStatus());

        waybill.clearNodes();
        if (form.getNodes() != null) {
            form.getNodes().stream()
                    .filter(n -> n.getEventTime() != null && n.getLocation() != null && !n.getLocation().isBlank())
                    .sorted(Comparator.comparing(TrackingNodeForm::getEventTime).reversed())
                    .forEach(nodeForm -> {
                        TrackingNode node = new TrackingNode();
                        node.setEventTime(nodeForm.getEventTime());
                        node.setLocation(nodeForm.getLocation().trim());
                        node.setRemark(nodeForm.getRemark() != null ? nodeForm.getRemark().trim() : null);
                        waybill.addNode(node);
                    });
        }

        return waybillRepository.save(waybill);
    }

    @Transactional
    public void delete(Long id) {
        waybillRepository.deleteById(id);
    }

    public WaybillForm toForm(Waybill waybill) {
        WaybillForm form = new WaybillForm();
        form.setId(waybill.getId());
        form.setTrackingNo(waybill.getTrackingNo());
        form.setSenderName(waybill.getSenderName());
        form.setSenderPhone(waybill.getSenderPhone());
        form.setReceiverName(waybill.getReceiverName());
        form.setReceiverPhone(waybill.getReceiverPhone());
        form.setOrigin(waybill.getOrigin());
        form.setDestination(waybill.getDestination());
        form.setStatus(waybill.getStatus());

        List<TrackingNodeForm> nodes = waybill.getNodes().stream().map(node -> {
            TrackingNodeForm nf = new TrackingNodeForm();
            nf.setEventTime(node.getEventTime());
            nf.setLocation(node.getLocation());
            nf.setRemark(node.getRemark());
            return nf;
        }).toList();
        form.setNodes(nodes);
        return form;
    }

    private void validateTrackingNoUnique(WaybillForm form) {
        String trackingNo = form.getTrackingNo().trim();
        if (form.getId() == null) {
            if (waybillRepository.existsByTrackingNo(trackingNo)) {
                throw new IllegalArgumentException("运单号已存在：" + trackingNo);
            }
        } else if (waybillRepository.existsByTrackingNoAndIdNot(trackingNo, form.getId())) {
            throw new IllegalArgumentException("运单号已存在：" + trackingNo);
        }
    }
}
