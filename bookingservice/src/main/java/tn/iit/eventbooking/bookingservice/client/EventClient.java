package tn.iit.eventbooking.bookingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "event-service", url = "${event-service.url}")
public interface EventClient {

    @GetMapping("/api/events/{id}")
    EventInfo getEvent(@PathVariable("id") Long id);
}
