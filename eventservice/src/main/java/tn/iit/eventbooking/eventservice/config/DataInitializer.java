package tn.iit.eventbooking.eventservice.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.iit.eventbooking.eventservice.model.Event;
import tn.iit.eventbooking.eventservice.repository.EventRepository;

@Component
public class DataInitializer implements CommandLineRunner {

    private final EventRepository eventRepository;

    public DataInitializer(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public void run(String... args) {
        if (eventRepository.count() > 0) {
            return;
        }

        Event devfest = new Event("DevFest Tunis", "2026-12-20", "IIT Tunis", 100, 100);
        eventRepository.save(devfest);

        Event workshop = new Event("Spring Boot Workshop", "2026-12-28", "IIT Tunis", 5, 5);
        eventRepository.save(workshop);
    }
}
