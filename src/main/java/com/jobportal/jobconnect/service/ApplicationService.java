package com.jobportal.jobconnect.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.jobportal.jobconnect.model.Application;
import com.jobportal.jobconnect.model.Job;
import com.jobportal.jobconnect.model.User;
import com.jobportal.jobconnect.repository.ApplicationRepository;
import com.jobportal.jobconnect.repository.JobRepository;
import com.jobportal.jobconnect.repository.UserRepository;

@Service
public class ApplicationService {

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private TwilioSMSService smsService;

    @Autowired
    private UserService userService;

    @Autowired
    private JobService jobService;

    /**
     * Applies for a job and saves application record.
     */
    public String applyForJob(Long userId, Long jobId, String name, String email, String phone) {

        Optional<Application> existing = applicationRepository.findByUserIdAndJobId(userId, jobId);
        if (existing.isPresent()) {
            return "You have already applied for this job.";
        }

        Application app = new Application();
        app.setUserId(userId);
        app.setJobId(jobId);
        app.setApplicantName(name);
        app.setApplicantEmail(email);
        app.setApplicantPhone(phone);
        app.setAppliedDate(LocalDateTime.now());
        app.setStatus("Applied");   // ✅ ensure status is set

        applicationRepository.save(app);

        return "Application submitted successfully!";
    }

    /**
     * Updates application status and notifies applicant via SMS.
     */
    public Application updateStatus(Long applicationId, String newStatus, Long employerId) {

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NoSuchElementException("Application not found"));

        Job job = jobRepository.findById(application.getJobId())
                .orElseThrow(() -> new NoSuchElementException("Job not found"));

        application.setStatus(newStatus);
        Application updated = applicationRepository.save(application);

        User user = userRepository.findById(application.getUserId())
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        String message = "Hi " + user.getFullName() +
                ", your application for the job '" + job.getTitle() +
                "' has been updated to: " + newStatus + ".";

        smsService.sendSMS(user.getMobileNumber(), message);

        return updated;
    }

    /**
     * Fetch applications directly by employer.
     */
    public List<Application> getApplicationsByEmployer(Long employerId) {
        return applicationRepository.findApplicationsByEmployerId(employerId);
    }

    public Optional<Application> findByUserIdAndJobId(Long userId, Long jobId) {
        return applicationRepository.findByUserIdAndJobId(userId, jobId);
    }

    public List<Application> getApplicationsByUserId(Long userId) {
        return applicationRepository.findByUserId(userId);
    }

    public User getApplicantById(Long userId) {
        return userRepository.findById(userId).orElse(null);
    }

    /**
     * ✅ Helper to fetch job title for email notifications.
     */
    public String getJobTitle(Long jobId) {
        return jobRepository.findById(jobId)
                .map(Job::getTitle)
                .orElse("Unknown Job");
    }
}