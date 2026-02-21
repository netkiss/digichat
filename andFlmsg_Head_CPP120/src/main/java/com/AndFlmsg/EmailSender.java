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
            props.put("mail.smtp.starttls.required", "true");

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

    public static void testEmailConnection() {
        String username = config.getPreferenceS("MY_EMAIL", "");
        String password = EmailSecurePreferences.getEmailPassword();

        if (username.isEmpty() || password == null || password.isEmpty()) {
            new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(AndFlmsg.myContext, "Заполните email и пароль в настройках", Toast.LENGTH_LONG).show()
            );
            return;
        }

        new Thread(() -> {
            try {
                Properties props = new Properties();
                props.put("mail.smtp.host", "smtp.gmail.com");
                props.put("mail.smtp.port", "587");
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.starttls.required", "true");
                
                // Доверяем сертификату Gmail явно
                // props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
                
                // Таймауты (в миллисекундах)
                props.put("mail.smtp.connectiontimeout", "15000");
                props.put("mail.smtp.timeout", "15000");
                props.put("mail.smtp.writetimeout", "15000");

                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(username, password);
                    }
                });

                // Тест подключения
                Transport transport = session.getTransport("smtp");
                transport.connect("smtp.gmail.com", 587, username, password);
                boolean connected = transport.isConnected();
                transport.close();

                if (connected) {
                    new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(AndFlmsg.myContext, "✓ Подключение к Gmail успешно!", Toast.LENGTH_SHORT).show()
                    );
                }

            } catch (MessagingException e) {
                e.printStackTrace();
                String errorMsg = "Ошибка подключения: " + getReadableError(e);
                new Handler(Looper.getMainLooper()).post(() ->
                    Toast.makeText(AndFlmsg.myContext, errorMsg, Toast.LENGTH_LONG).show()
                );
            }
        }).start();
    }

    // Вспомогательный метод для расшифровки ошибок
    private static String getReadableError(MessagingException e) {
        String msg = e.getMessage();
        if (msg == null) return "Неизвестная ошибка";
        
        if (msg.contains("Unknown host")) return "Нет интернета или DNS-ошибка";
        if (msg.contains("connect timed out")) return "Таймаут: проверьте сеть/фаервол";
        if (msg.contains("Authentication failed") || msg.contains("535")) 
            return "Неверный логин/пароль (используйте App Password!)";
        if (msg.contains("SocketException") || msg.contains("couldn't connect")) 
            return "Блок сети: порт 587 может быть закрыт";
        if (msg.contains("SSLHandshakeException")) 
            return "Ошибка SSL: проверьте дату/время на устройстве";
            
        return msg;
    }
}
