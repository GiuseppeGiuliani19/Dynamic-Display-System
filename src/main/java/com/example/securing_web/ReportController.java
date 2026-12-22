package com.example.securing_web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;

@Controller
public class ReportController {

    private final static Logger LOGGER = Logger.getLogger(ReportController.class.getName());

    @Autowired
    private SegnalazioneRepository segnalazioneRepository;

    @GetMapping("/report")
    public String getReportPage(@RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
                                @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
                                @RequestParam(value = "idImpianto", required = false) Long idImpianto,
                                Model model) {
        List<Object[]> impressions;

        if (outOfRange(startDate) || outOfRange(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (startDate != null && endDate != null) {
            // Il modulo invia ore e minuti: il minuto finale va incluso per intero
            endDate = endDate.plusMinutes(1).minusNanos(1000);
            if (idImpianto != null) {
                LOGGER.info("Fetching impressions for idImpianto " + idImpianto + " between " + startDate + " and " + endDate);
                impressions = segnalazioneRepository.findImpressionsBetweenDatesAndIdImpianto(startDate, endDate, idImpianto);
            } else {
                LOGGER.info("Fetching impressions between " + startDate + " and " + endDate);
                impressions = segnalazioneRepository.findImpressionsBetweenDates(startDate, endDate);
            }
        } else {
            LOGGER.info("Fetching all impressions");
            impressions = segnalazioneRepository.findAllImpressions();
        }

        model.addAttribute("impressions", impressions);
        return "report";
    }

    /** MySQL non conserva date fuori da questi anni. */
    private static boolean outOfRange(LocalDateTime date) {
        return date != null && (date.getYear() < 1970 || date.getYear() > 9998);
    }
}
