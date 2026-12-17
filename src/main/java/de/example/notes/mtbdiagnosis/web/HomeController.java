package de.example.notes.mtbdiagnosis.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

	/** MTB-122: the episode of care is the main input, so the start page is the episode list. */
	@GetMapping("/")
	String home() {
		return "redirect:/episodes";
	}
}
