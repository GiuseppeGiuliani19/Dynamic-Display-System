package com.example.securing_web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.logging.Logger;

@Controller
public class ImpiantoController {

    private final static Logger LOGGER = Logger.getLogger(ImpiantoController.class.getName());

    private static final Set<String> PALINSESTI = Set.of("pal1", "pal2", "pal3", "pal4", "pal5");
    private static final Set<String> STATI = Set.of("attivo", "disattivo");

    @Autowired
    private ImpiantoRepository impiantoRepository;

    @Autowired
    private PalinsestoRepository palinsestoRepository;

    @Autowired
    private AvvisoAccessoRepository avvisi;

    @GetMapping("/impianti")
    public String listImpianti(Model model) {
        LOGGER.info("Entering listImpianti method");
        model.addAttribute("impianti", impiantoRepository.findAll());
        model.addAttribute("avvisi", avvisi.findTop20ByQuandoAfterOrderByQuandoDesc(LocalDateTime.now().minusDays(7)));
        return "impianti";
    }

    @GetMapping("/modificaImpianto")
    public String modificaImpianto(@RequestParam Long idimpianto, Model model) {
        LOGGER.info("Entering modificaImpianto method with idimpianto: " + idimpianto);
        Impianto impianto = impiantoRepository.findById(idimpianto).orElse(null);
        if (impianto == null) {
            return "redirect:/impianti";
        }
        model.addAttribute("impianto", impianto);
        return "modificaImpianto";
    }

    @PostMapping("/updateImpianto")
    @Transactional
    public String updateImpianto(@RequestParam Long idimpianto,
                                 @RequestParam String descrizione,
                                 @RequestParam double latitudine,
                                 @RequestParam double longitudine,
                                 @RequestParam String path,
                                 @RequestParam String status) {
        Impianto impianto = impiantoRepository.findById(idimpianto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        save(impianto, descrizione, latitudine, longitudine, path, status);
        return "redirect:/impianti";
    }

    @GetMapping("/aggiungiImpianto")
    public String aggiungiImpiantoForm(Model model) {
        model.addAttribute("impianto", new Impianto());
        return "aggiungiImpianto";
    }

    @PostMapping("/aggiungiImpianto")
    @Transactional
    public String aggiungiImpianto(@RequestParam String descrizione,
                                   @RequestParam double latitudine,
                                   @RequestParam double longitudine,
                                   @RequestParam String path,
                                   @RequestParam String status) {
        save(new Impianto(), descrizione, latitudine, longitudine, path, status);
        return "redirect:/impianti";
    }

    /** Salva insieme l'impianto e il suo palinsesto, dopo aver controllato i dati: il modulo si può aggirare. */
    private void save(Impianto impianto, String descrizione, double latitudine, double longitudine,
                      String path, String status) {
        String testo = descrizione.strip();
        if (testo.isEmpty() || testo.length() > 255 || !(Math.abs(latitudine) <= 90) || !(Math.abs(longitudine) <= 180)
                || !PALINSESTI.contains(path) || !STATI.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        impianto.setDescrizione(testo);
        impianto.setLatitudine(latitudine);
        impianto.setLongitudine(longitudine);
        impianto.setPath(path);
        impianto.setStatus(status);
        Long id = impiantoRepository.save(impianto).getIdimpianto();

        Palinsesto palinsesto = palinsestoRepository.findByIdimpianto(id);
        if (palinsesto == null) {
            palinsesto = new Palinsesto();
            palinsesto.setIdimpianto(id);
        }
        palinsesto.setPath(path);
        palinsestoRepository.save(palinsesto);
        LOGGER.info("Impianto salvato: ID=" + id);
    }

    @PostMapping("/cancellaImpianto")
    @Transactional
    public String cancellaImpianto(@RequestParam Long idimpianto) {
        Palinsesto palinsesto = palinsestoRepository.findByIdimpianto(idimpianto);
        if (palinsesto != null) {
            palinsestoRepository.delete(palinsesto);
        }
        impiantoRepository.deleteById(idimpianto);
        LOGGER.info("Impianto cancellato: ID=" + idimpianto);
        return "redirect:/impianti";
    }

    @GetMapping("/visualizzaPalinsesto")
    public String visualizzaPalinsesto(@RequestParam Long idimpianto, Model model) {
        LOGGER.info("Entering visualizzaPalinsesto method with idimpianto: " + idimpianto);

        Impianto impianto = impiantoRepository.findById(idimpianto).orElse(null);
        if (impianto == null) {
            LOGGER.warning("Impianto non trovato per idimpianto: " + idimpianto);
            return "impiantoNonAttivo";
        }

        if ("disattivo".equalsIgnoreCase(impianto.getStatus())) {
            LOGGER.warning("Impianto con idimpianto: " + idimpianto + " è disattivo.");
            return "impiantoNonAttivo";
        }

        Palinsesto palinsesto = palinsestoRepository.findByIdimpianto(idimpianto);
        if (palinsesto != null) {
            String pathWithExtension = "/xml/" + palinsesto.getPath() + ".xml";
            LOGGER.info("Path with extension: " + pathWithExtension);
            model.addAttribute("path", pathWithExtension);
            return "visualizzaPalinsesto";
        }

        LOGGER.warning("Palinsesto non trovato per idimpianto: " + idimpianto);
        return "impiantoNonAttivo";
    }

}
