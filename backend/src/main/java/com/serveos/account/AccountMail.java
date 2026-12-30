package com.serveos.account;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

// Writes and sends emails about someone's account.
@Component
class AccountMail {

	private static final Logger log = LoggerFactory.getLogger(AccountMail.class);

	private final JavaMailSender sender;

	private final String from;

	// Comes from our settings, never from the request, or an attacker could make us email links to their own site.
	private final String websiteUrl;

	AccountMail(JavaMailSender sender, @Value("${zestpin.mail-from}") String from,
			@Value("${zestpin.website-url}") String websiteUrl) {
		this.sender = sender;
		this.from = from;
		this.websiteUrl = websiteUrl;
	}

	// The secret comes after the #, a part of the address that browsers never send to a server.
	void sendResetLink(String email, String token) {
		send(email, "Reset your ZestPin password", """
				Someone asked to reset the password for your ZestPin account.

				Choose a new password here:
				%s/#reset=%s

				The link works once, for %d minutes.

				If this wasn't you, ignore this email. Your password stays the same.
				""".formatted(websiteUrl, token, PasswordResetService.LINK_LIFETIME.toMinutes()));
	}

	void sendPasswordChanged(String email) {
		send(email, "Your ZestPin password was changed", """
				The password for your ZestPin account was just changed, and every device was logged out.

				If this wasn't you, reset your password right away:
				%s/#forgot
				""".formatted(websiteUrl));
	}

	private void send(String email, String subject, String text) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(email);
		message.setSubject(subject);
		message.setText(text);
		try {
			sender.send(message);
		}
		catch (MailException ex) {
			// The full error can contain the email itself, and a reset link must never appear in a log.
			log.error("Couldn't send the email \"{}\" ({})", subject, ex.getClass().getSimpleName());
		}
	}

}
