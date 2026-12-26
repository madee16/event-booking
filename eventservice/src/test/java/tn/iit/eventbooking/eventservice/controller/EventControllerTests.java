package tn.iit.eventbooking.eventservice.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tn.iit.eventbooking.eventservice.dto.EventDTO;
import tn.iit.eventbooking.eventservice.exception.BadRequestException;
import tn.iit.eventbooking.eventservice.exception.ConflictException;
import tn.iit.eventbooking.eventservice.exception.GlobalExceptionHandler;
import tn.iit.eventbooking.eventservice.exception.ResourceNotFoundException;
import tn.iit.eventbooking.eventservice.service.EventService;

@ExtendWith(MockitoExtension.class)
class EventControllerTests {

    @Mock
    private EventService eventService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new EventController(eventService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAllReturnsEvents() throws Exception {
        when(eventService.findAll()).thenReturn(List.of(
                new EventDTO(1L, "DevFest Tunis", "2026-12-20", "IIT", 100, 100)
        ));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("DevFest Tunis"))
                .andExpect(jsonPath("$[0].remainingSeats").value(100));
    }

    @Test
    void getByIdReturns404WhenEventDoesNotExist() throws Exception {
        when(eventService.findById(42L)).thenThrow(new ResourceNotFoundException("Event 42 not found"));

        mockMvc.perform(get("/api/events/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Event 42 not found"));
    }

    @Test
    void getByIdReturns400WhenIdIsNotNumeric() throws Exception {
        mockMvc.perform(get("/api/events/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid parameter: id"));
    }

    @Test
    void createReturns201WithEvent() throws Exception {
        EventDTO created = new EventDTO(1L, "DevFest Tunis", "2026-12-20", "IIT", 100, 100);
        when(eventService.create(any(EventDTO.class))).thenReturn(created);

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"DevFest Tunis\",\"date\":\"2026-12-20\",\"location\":\"IIT\",\"capacity\":100}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("DevFest Tunis"))
                .andExpect(jsonPath("$.capacity").value(100))
                .andExpect(jsonPath("$.remainingSeats").value(100));
    }

    @Test
    void createReturns400WhenBodyIsInvalid() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"date\":\"2026-12-20\",\"location\":\"IIT\",\"capacity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").value("Title is required"))
                .andExpect(jsonPath("$.errors.capacity").value("Capacity must be at least 1"));
    }

    @Test
    void createReturns400WhenRemainingSeatsExceedCapacity() throws Exception {
        when(eventService.create(any(EventDTO.class)))
                .thenThrow(new BadRequestException("Remaining seats cannot exceed capacity"));

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Cloud Day\",\"date\":\"2026-12-20\",\"location\":\"IIT\",\"capacity\":10,\"remainingSeats\":20}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Remaining seats cannot exceed capacity"));
    }

    @Test
    void createReturns409WhenEventAlreadyExists() throws Exception {
        when(eventService.create(any(EventDTO.class)))
                .thenThrow(new ConflictException("Event DevFest Tunis on 2026-12-20 already exists"));

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"DevFest Tunis\",\"date\":\"2026-12-20\",\"location\":\"IIT\",\"capacity\":100}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Event DevFest Tunis on 2026-12-20 already exists"));
    }

    @Test
    void createReturns400WhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"DevFest\","))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed JSON request"));
    }

    @Test
    void updateReturns200WithUpdatedEvent() throws Exception {
        EventDTO updated = new EventDTO(1L, "DevFest Updated", "2026-12-21", "Main Hall", 120, 80);
        when(eventService.update(eq(1L), any(EventDTO.class))).thenReturn(updated);

        mockMvc.perform(put("/api/events/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"DevFest Updated\",\"date\":\"2026-12-21\",\"location\":\"Main Hall\",\"capacity\":120,\"remainingSeats\":80}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("DevFest Updated"))
                .andExpect(jsonPath("$.remainingSeats").value(80));
    }

    @Test
    void deleteReturns204WhenEventExists() throws Exception {
        mockMvc.perform(delete("/api/events/1"))
                .andExpect(status().isNoContent());

        verify(eventService).delete(1L);
    }

    @Test
    void deleteReturns404WhenEventDoesNotExist() throws Exception {
        doThrow(new ResourceNotFoundException("Event 42 not found")).when(eventService).delete(42L);

        mockMvc.perform(delete("/api/events/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Event 42 not found"));
    }
}
