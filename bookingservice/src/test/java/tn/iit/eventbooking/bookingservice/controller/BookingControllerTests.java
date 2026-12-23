package tn.iit.eventbooking.bookingservice.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tn.iit.eventbooking.bookingservice.dto.BookingDTO;
import tn.iit.eventbooking.bookingservice.exception.ConflictException;
import tn.iit.eventbooking.bookingservice.exception.GlobalExceptionHandler;
import tn.iit.eventbooking.bookingservice.exception.ResourceNotFoundException;
import tn.iit.eventbooking.bookingservice.exception.ServiceUnavailableException;
import tn.iit.eventbooking.bookingservice.service.BookingService;

@ExtendWith(MockitoExtension.class)
class BookingControllerTests {

    @Mock
    private BookingService bookingService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new BookingController(bookingService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createReturns201WithBooking() throws Exception {
        BookingDTO created = new BookingDTO(1L, 1L, "Sara Ben Ali", 2L, "DevFest Tunis", 2);
        when(bookingService.create(any(BookingDTO.class))).thenReturn(created);

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"eventId\":2,\"seats\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.userName").value("Sara Ben Ali"))
                .andExpect(jsonPath("$.eventTitle").value("DevFest Tunis"))
                .andExpect(jsonPath("$.seats").value(2));
    }

    @Test
    void createReturns400WhenBodyIsInvalid() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"eventId\":2,\"seats\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.seats").value("Seats must be at least 1"));
    }

    @Test
    void createReturns400WhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed JSON request"));
    }

    @Test
    void createReturns404WhenUserOrEventIsUnknown() throws Exception {
        when(bookingService.create(any(BookingDTO.class)))
                .thenThrow(new ResourceNotFoundException("User 99 not found"));

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":99,\"eventId\":2,\"seats\":2}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User 99 not found"));
    }

    @Test
    void createReturns409WhenSeatsAreNotEnough() throws Exception {
        when(bookingService.create(any(BookingDTO.class)))
                .thenThrow(new ConflictException("Not enough seats for event 2"));

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"eventId\":2,\"seats\":3}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Not enough seats for event 2"));
    }

    @Test
    void createReturns503WhenACalledServiceIsDown() throws Exception {
        when(bookingService.create(any(BookingDTO.class)))
                .thenThrow(new ServiceUnavailableException("Event service is not available"));

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"eventId\":2,\"seats\":2}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("Event service is not available"));
    }

    @Test
    void getByIdReturns404WhenBookingDoesNotExist() throws Exception {
        when(bookingService.findById(42L)).thenThrow(new ResourceNotFoundException("Booking 42 not found"));

        mockMvc.perform(get("/api/bookings/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Booking 42 not found"));
    }
}
