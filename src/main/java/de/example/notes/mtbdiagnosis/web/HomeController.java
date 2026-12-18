package de.example.notes.mtbdiagnosis.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

	/** MTB-123: the patient is the top level of the GUI, so the start page is the patient list. */
	@GetMapping("/")
	String home() {
		return "redirect:/patients";
	}
}
