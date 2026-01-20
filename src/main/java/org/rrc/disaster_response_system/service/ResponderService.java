package org.rrc.disaster_response_system.service;

import org.rrc.disaster_response_system.entity.Responder;
import org.rrc.disaster_response_system.repository.ResponderRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ResponderService {

    private final ResponderRepository responderRepository;

    public ResponderService(ResponderRepository responderRepository) {
        this.responderRepository = responderRepository;
    }

    public List<Responder> getAllResponders() {
        return responderRepository.findAll();
    }

    public List<Responder> getAvailableResponders() {
        return responderRepository.findByAvailable(true);
    }

    public Responder addResponder(Responder responder) {
        return responderRepository.save(responder);
    }

    // Save or update a responder
    public Responder saveResponder(Responder responder) {
        return responderRepository.save(responder);
    }

    public Responder updateAvailability(Long id, boolean available) {
        Responder responder = responderRepository.findById(id).orElse(null);
        if (responder != null) {
            responder.setAvailable(available);
            responderRepository.save(responder);
        }
        return responder;
    }

    public void deleteResponder(Long id) {
        responderRepository.deleteById(id);
    }
}