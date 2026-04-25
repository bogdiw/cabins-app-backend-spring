package com.cabins.service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendBookingConfirmation(String toEmail, String username, String cabinName,
                                        String startDate, String endDate, String totalPrice) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setTo(toEmail);
            helper.setSubject("Booking Confirmation - iaCabana");
            helper.setText("""
                <html>
                <body>
                    <h2>Booking Confirmed!</h2>
                    <p>Hi %s,</p>
                    <p>Your booking has been confirmed:</p>
                    <ul>
                        <li><strong>Cabin:</strong> %s</li>
                        <li><strong>Check-in:</strong> %s</li>
                        <li><strong>Check-out:</strong> %s</li>
                        <li><strong>Total Price:</strong> $%s</li>
                    </ul>
                    <p>Enjoy your stay!</p>
                    <p>The iaCabana Team</p>
                </body>
                </html>
                """.formatted(username, cabinName, startDate, endDate, totalPrice), true);
            mailSender.send(message);
        } catch (Exception e) {
            // Log but don't rethrow - email failure shouldn't block booking
        }
    }

    public void sendFeedbackNotification(String name, String email, String category,
                                          int rating, boolean contactBack, String message) {
        try {
            MimeMessage mail = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mail, true);
            helper.setTo("admin@iacabana.com");
            helper.setSubject("New Feedback - " + category);
            helper.setText("""
                <html>
                <body>
                    <h2>New Feedback Received</h2>
                    <ul>
                        <li><strong>From:</strong> %s (%s)</li>
                        <li><strong>Category:</strong> %s</li>
                        <li><strong>Rating:</strong> %d / 5</li>
                        <li><strong>Wants contact back:</strong> %s</li>
                    </ul>
                    <h3>Message:</h3>
                    <p>%s</p>
                </body>
                </html>
                """.formatted(name, email, category, rating, contactBack ? "Yes" : "No", message), true);
            mailSender.send(mail);
        } catch (Exception e) {
            // Log but don't rethrow
        }
    }

    public void sendWelcomeEmail(String toEmail, String username) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setTo(toEmail);
            helper.setSubject("Welcome to iaCabana!");
            helper.setText("""
                <html>
                <body>
                    <h2>Welcome to iaCabana!</h2>
                    <p>Hi %s,</p>
                    <p>Your account has been created successfully. Start exploring and booking amazing cabins!</p>
                    <p>The iaCabana Team</p>
                </body>
                </html>
                """.formatted(username), true);
            mailSender.send(message);
        } catch (Exception e) {
            // Log but don't rethrow
        }
    }
}
