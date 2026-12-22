package com.aryangupta.hospital.controller;

import com.aryangupta.hospital.dto.WaitingListRequest;
import com.aryangupta.hospital.model.WaitingListEntry;
import com.aryangupta.hospital.service.WaitingListService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/waiting-list")
public class WaitingListController {
    private final WaitingListService service;
    public WaitingListController(WaitingListService service) { this.service = service; }

    @GetMapping
    public List<WaitingListEntry> queue() { return service.queue(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WaitingListEntry join(@RequestBody WaitingListRequest request) { return service.join(request); }

    @PostMapping("/{id}/cancel")
    public WaitingListEntry cancel(@PathVariable long id) { return service.cancel(id); }
}
