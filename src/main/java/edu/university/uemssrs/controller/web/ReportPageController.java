package edu.university.uemssrs.controller.web;

import edu.university.uemssrs.dto.request.SubmitReportRequest;
import edu.university.uemssrs.dto.response.ReportResponse;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.security.CurrentUserService;
import edu.university.uemssrs.service.CaseCategoryService;
import edu.university.uemssrs.service.ReportService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

/**
 * Handles report listing, submission, and detail pages for authenticated users.
 */
@Controller
@RequestMapping("/reports")
public class ReportPageController {

    private static final int PAGE_SIZE = 10;

    private final ReportService reportService;
    private final CaseCategoryService caseCategoryService;
    private final CurrentUserService currentUserService;

    public ReportPageController(
            ReportService reportService,
            CaseCategoryService caseCategoryService,
            CurrentUserService currentUserService) {

        this.reportService = reportService;
        this.caseCategoryService = caseCategoryService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String listMyReports(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        int safePage = Math.max(page, 0);

        Pageable pageable = PageRequest.of(
                safePage,
                PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "submittedAt")
        );

        Page<ReportResponse> reports = reportService.getReportResponsesByReporter(
                currentUser.getId(),
                pageable
        );

        model.addAttribute("activeNav", "reports");
        model.addAttribute("pageTitle", "My Reports");
        model.addAttribute("pageSubtitle", "REPORTER PORTAL");
        model.addAttribute("reports", reports);
        model.addAttribute("currentPage", reports.getNumber());
        model.addAttribute("totalPages", reports.getTotalPages());
        model.addAttribute("totalItems", reports.getTotalElements());
        model.addAttribute("hasPrevious", reports.hasPrevious());
        model.addAttribute("hasNext", reports.hasNext());

        return "portal/reports";
    }

    @GetMapping("/create")
    public String showCreateReportForm(Model model) {
        if (!model.containsAttribute("reportForm")) {
            model.addAttribute("reportForm", new SubmitReportRequest());
        }
        prepareCreateFormModel(model);
        return "portal/create-report";
    }

    @PostMapping("/create")
    public String submitReport(
            Authentication authentication,
            @Valid @ModelAttribute("reportForm") SubmitReportRequest reportForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        User currentUser = currentUserService.getRequiredUser(authentication);

        if (bindingResult.hasErrors()) {
            prepareCreateFormModel(model);
            return "portal/create-report";
        }

        try {
            reportService.submitReport(reportForm, currentUser.getId());

            String message = reportForm.isAnonymous()
                    ? "Your anonymous report has been submitted successfully."
                    : "Your report has been submitted successfully.";

            redirectAttributes.addFlashAttribute("successMessage", message);
            return "redirect:/reports";

        } catch (IllegalArgumentException | IllegalStateException exception) {
            model.addAttribute("errorMessage", exception.getMessage());
            prepareCreateFormModel(model);
            return "portal/create-report";
        }
    }

    @GetMapping("/{reportId}")
    public String viewReportDetail(
            @PathVariable UUID reportId,
            Authentication authentication,
            Model model) {

        User currentUser = currentUserService.getRequiredUser(authentication);
        boolean isStaff = currentUserService.isStaff(authentication);

        ReportResponse report = reportService.getReportResponseForUser(
                reportId,
                currentUser.getId(),
                isStaff
        );

        model.addAttribute("activeNav", "reports");
        model.addAttribute("pageTitle", "Report Details");
        model.addAttribute("pageSubtitle", "REPORTER PORTAL");
        model.addAttribute("report", report);

        return "portal/report-detail";
    }

    private void prepareCreateFormModel(Model model) {
        model.addAttribute("activeNav", "create-report");
        model.addAttribute("pageTitle", "Submit a Report");
        model.addAttribute("pageSubtitle", "REPORTER PORTAL");
        model.addAttribute("categories", caseCategoryService.getActiveCategoryResponses());
    }
}
