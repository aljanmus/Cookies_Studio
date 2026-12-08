package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;

import ca.sheridancollege.aljanmus.services.DeliveryDateService;
import ca.sheridancollege.aljanmus.services.DeliveryDateService.DateOption;

public class DeliveryDateServiceTests {

    private final LocalDate today = LocalDate.of(2026, 12, 7);

    private DeliveryDateService createService(int hour, int minute) {

        ZoneId zone = ZoneId.of("America/Toronto");

        LocalDateTime dateTime = today.atTime(hour, minute);

        Clock clock = Clock.fixed(
                dateTime.atZone(zone).toInstant(), zone);

        return new DeliveryDateService(clock);
    }

    @Test
    public void testEarliestDateBeforeCutoff() {

        DeliveryDateService service = createService(10, 0);

        assertEquals(today, service.getEarliestDate());
    }

    @Test
    public void testEarliestDateJustBeforeCutoff() {

        DeliveryDateService service = createService(17, 59);

        assertEquals(today, service.getEarliestDate());
    }

    @Test
    public void testEarliestDateAtCutoff() {

        DeliveryDateService service = createService(18, 0);

        assertEquals(today.plusDays(1),
                service.getEarliestDate());
    }

    @Test
    public void testEarliestDateAfterCutoff() {

        DeliveryDateService service = createService(19, 0);

        assertEquals(today.plusDays(1),
                service.getEarliestDate());
    }

    @Test
    public void testLatestDate() {

        DeliveryDateService service = createService(10, 0);

        assertEquals(today.plusDays(14),
                service.getLatestDate());
    }

    @Test
    public void testNullDate() {

        DeliveryDateService service = createService(10, 0);

        assertEquals("Please choose a delivery date.",
                service.checkDate(null));
    }

    @Test
    public void testPastDate() {

        DeliveryDateService service = createService(10, 0);

        assertEquals(
                "The earliest date we can deliver is Monday, December 7.",
                service.checkDate(today.minusDays(1)));
    }

    @Test
    public void testValidSameDayDate() {

        DeliveryDateService service = createService(10, 0);

        assertNull(service.checkDate(today));
    }

    @Test
    public void testSameDayAfterCutoff() {

        DeliveryDateService service = createService(19, 0);

        assertEquals(
                "The earliest date we can deliver is Tuesday, December 8.",
                service.checkDate(today));
    }

    @Test
    public void testValidNextDayDate() {

        DeliveryDateService service = createService(19, 0);

        assertNull(service.checkDate(today.plusDays(1)));
    }

    @Test
    public void testValidFutureDate() {

        DeliveryDateService service = createService(10, 0);

        assertNull(service.checkDate(today.plusDays(7)));
    }

    @Test
    public void testMaximumAllowedDate() {

        DeliveryDateService service = createService(10, 0);

        assertNull(service.checkDate(today.plusDays(14)));
    }

    @Test
    public void testDateBeyondMaximum() {

        DeliveryDateService service = createService(10, 0);

        assertEquals(
                "You can only choose a date up to 14 days ahead.",
                service.checkDate(today.plusDays(15)));
    }

    @Test
    public void testAvailableDatesBeforeCutoff() {

        DeliveryDateService service = createService(10, 0);

        List<DateOption> dates = service.getAvailableDates();

        assertEquals(15, dates.size());

        assertEquals(today.toString(),
                dates.get(0).getValue());

        assertEquals(today.plusDays(14).toString(),
                dates.get(14).getValue());
    }

    @Test
    public void testAvailableDatesAfterCutoff() {

        DeliveryDateService service = createService(19, 0);

        List<DateOption> dates = service.getAvailableDates();

        assertEquals(14, dates.size());

        assertEquals(today.plusDays(1).toString(),
                dates.get(0).getValue());

        assertEquals(today.plusDays(14).toString(),
                dates.get(13).getValue());
    }

    @Test
    public void testAvailableDatesInOrder() {

        DeliveryDateService service = createService(10, 0);

        List<DateOption> dates = service.getAvailableDates();

        for (int i = 0; i < dates.size(); i++) {

            assertEquals(today.plusDays(i).toString(),
                    dates.get(i).getValue());
        }
    }

    @Test
    public void testDateFormatting() {

        DeliveryDateService service = createService(10, 0);

        assertEquals("Monday, December 7",
                service.format(today));
    }

    @Test
    public void testDateOption() {

        DateOption option = new DateOption(
                "2026-12-07", "Monday, December 7");

        assertEquals("2026-12-07", option.getValue());

        assertEquals("Monday, December 7", option.getLabel());
    }

    @Test
    public void testHolidayDateAllowed() {

        DeliveryDateService service = createService(10, 0);

        assertNull(service.checkDate(
                LocalDate.of(2026, 12, 8)));

        // Christmas Day is within the booking window
        // when the current date is December 20.
        ZoneId zone = ZoneId.of("America/Toronto");

        Clock clock = Clock.fixed(
                LocalDateTime.of(2026, 12, 20, 10, 0)
                        .atZone(zone).toInstant(), zone);

        DeliveryDateService holidayService =
                new DeliveryDateService(clock);

        assertNull(holidayService.checkDate(
                LocalDate.of(2026, 12, 25)));
    }
}
