package org.rrc.disaster_response_system.controller;

import org.rrc.disaster_response_system.entity.Responder;
import org.rrc.disaster_response_system.service.ResponderService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/responders")
@CrossOrigin(origins = "*")
public class ResponderController {

    private final ResponderService responderService;

    public ResponderController(ResponderService responderService) {
        this.responderService = responderService;
    }

    // List all responders (authenticated users)
    @GetMapping
    public List<Responder> getAll() {
        return responderService.getAllResponders();
    }

    // List available responders (authenticated users)
    @GetMapping("/available")
    public List<Responder> getAvailable() {
        return responderService.getAvailableResponders();
    }

    // Create responder (Admin or Disaster Officer)
    @PreAuthorize("hasAnyRole('ADMIN','DISASTER_OFFICER')")
    @PostMapping
    public Responder create(@RequestBody Responder responder) {
        return responderService.addResponder(responder);
    }

    // Update responder (Admin or Disaster Officer)
    @PreAuthorize("hasAnyRole('ADMIN','DISASTER_OFFICER')")
    @PutMapping("/{id}")
    public Responder update(@PathVariable Long id, @RequestBody Responder responder) {
        responder.setId(id);
        return responderService.saveResponder(responder);
    }

    // Update availability (Admin or Disaster Officer)
    @PreAuthorize("hasAnyRole('ADMIN','DISASTER_OFFICER')")
    @PutMapping("/{id}/availability")
    public Responder setAvailability(@PathVariable Long id, @RequestParam boolean available) {
        return responderService.updateAvailability(id, available);
    }

    // Delete responder (Admin or Disaster Officer)
    @PreAuthorize("hasAnyRole('ADMIN','DISASTER_OFFICER')")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        responderService.deleteResponder(id);
    }
}