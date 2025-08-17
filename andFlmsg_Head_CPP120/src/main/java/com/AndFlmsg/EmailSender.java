package com.AndFlmsg;

// EmailSender.java
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.util.Properties;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class EmailSender {

    public static void sendEmail(/*String subject, */String message) {
        String username = config.getPreferenceS("MY_EMAIL", "");
        String recipient = config.getPreferenceS("GATE_EMAIL", "");

        new Thread(() -> {
            String password = EmailSecurePreferences.getEmailPassword(); // EMAIL_PASSWORD
            if (password == null || password.isEmpty()) {
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(AndFlmsg.myContext, "Пароль не найден", Toast.LENGTH_LONG).show()
                );
                return;
            }

            Properties props = new Properties();
            props.put("mail.smtp.host", "smtp.gmail.com");
            props.put("mail.smtp.port", "587");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");

            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username, password);
                }
            });

            try {
                Message mimeMessage = new MimeMessage(session);
                mimeMessage.setFrom(new InternetAddress(username));
                mimeMessage.setRecipient(Message.RecipientType.TO, new InternetAddress(recipient));
                /*mimeMessage.setSubject(subject);
                mimeMessage.setText(message);*/

                mimeMessage.setSubject(message);
                mimeMessage.setText("This letter was received by radio\nWrite your answer in the subject");

                Transport.send(mimeMessage);

                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(AndFlmsg.myContext, "Письмо отправлено", Toast.LENGTH_SHORT).show()
                );

            } catch (MessagingException e) {
                e.printStackTrace();
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(AndFlmsg.myContext, "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
            }
        }).start();
    }
}