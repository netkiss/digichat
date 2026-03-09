package com.AndFlmsg;

import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import android.util.Log;

import java.util.Properties;
import java.net.UnknownHostException;
import java.net.SocketTimeoutException;
import java.net.InetSocketAddress;
import java.net.InetAddress;
import java.io.IOException;
import java.net.Socket;
import java.util.Date;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class EmailSender {

    // =================================================================
    // 1. МЕТОД ОТПРАВКИ ПИСЬМА
    // =================================================================
    public static void sendEmail(String message) {
        String username = config.getPreferenceS("MY_EMAIL", "");
        String recipient = config.getPreferenceS("GATE_EMAIL", "");

        new Thread(() -> {
            String password = EmailSecurePreferences.getEmailPassword();
            if (password == null || password.isEmpty()) {
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(AndFlmsg.myContext, "Пароль не найден в настройках", Toast.LENGTH_LONG).show()
                );
                return;
            }

            try {
                Properties props = new Properties();
                // Настройки для Яндекс (SMTP)
                props.put("mail.smtp.host", "smtp.yandex.ru");
                props.put("mail.smtp.port", "465");
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
                props.put("mail.smtp.socketFactory.fallback", "false");
                props.put("mail.smtp.socketFactory.port", "465");
                props.put("mail.smtp.ssl.enable", "true");
                props.put("mail.smtp.ssl.trust", "smtp.yandex.ru");
                props.put("mail.smtp.connectiontimeout", "30000");
                props.put("mail.smtp.timeout", "30000");

                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(username, password);
                    }
                });

                // Используем тип MimeMessage, а не Message
                MimeMessage mimeMessage = new MimeMessage(session);
                mimeMessage.setFrom(new InternetAddress(username));
                mimeMessage.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient));

                mimeMessage.setSubject("Сообщение от радиошлюза", "UTF-8");
                mimeMessage.setSentDate(new Date());

                String bodyText = "Сообщение получено через радиоканал AndFlmsg.\n\n" +
                        "Позывной: " + config.getPreferenceS("CALL", "N/A") + "\n" +
                        "--------------------------------\n" +
                        (message != null ? message : "[Нет содержимого]") + "\n" +
                        "--------------------------------\n\n" +
                        "Ответьте на это письмо, чтобы отправить сообщение обратно. Текст пишите в ТЕМЕ";

                mimeMessage.setText(bodyText, "UTF-8");
                mimeMessage.setHeader("X-Mailer", "AndFlmsg-Android");

                Transport.send(mimeMessage);

                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(AndFlmsg.myContext, "Письмо отправлено", Toast.LENGTH_SHORT).show()
                );

            } catch (MessagingException e) {
                e.printStackTrace();
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(AndFlmsg.myContext, "Ошибка: " + getReadableError(e), Toast.LENGTH_LONG).show()
                );
            }
        }).start();
    }

    // =================================================================
    // 2. МЕТОД ПРОВЕРКИ СОЕДИНЕНИЯ
    // =================================================================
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
            // Форсируем IPv4 (критично для мобильных сетей)
            System.setProperty("java.net.preferIPv4Stack", "true");

            try {
                Properties props = new Properties();
                props.put("mail.smtp.host", "smtp.yandex.ru");
                props.put("mail.smtp.port", "465");
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
                props.put("mail.smtp.ssl.enable", "true");
                props.put("mail.smtp.ssl.trust", "smtp.yandex.ru");
                props.put("mail.smtp.connectiontimeout", "30000");
                props.put("mail.smtp.timeout", "30000");

                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(username, password);
                    }
                });

                // Тест подключения (без отправки письма)
                Transport transport = session.getTransport("smtps");
                transport.connect("smtp.yandex.ru", 465, username, password);

                if (transport.isConnected()) {
                    transport.close();
                    new Handler(Looper.getMainLooper()).post(() ->
                            Toast.makeText(AndFlmsg.myContext, "✓ Соединение с Яндекс успешно!", Toast.LENGTH_SHORT).show()
                    );
                }

            } catch (MessagingException e) {
                e.printStackTrace();
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(AndFlmsg.myContext, "Ошибка подключения: " + getReadableError(e), Toast.LENGTH_LONG).show()
                );
            }
        }).start();
    }

    // =================================================================
    // 3. ВСПОМОГАТЕЛЬНЫЙ МЕТОД (РАСШИФРОВКА ОШИБОК)
    // =================================================================
    private static String getReadableError(MessagingException e) {
        String msg = e.getMessage();
        if (msg == null) return "Неизвестная ошибка";
        if (msg.contains("Authentication failed") || msg.contains("535"))
            return "Неверный логин/пароль (используйте Пароль Приложений!)";
        if (msg.contains("SocketTimeoutException") || msg.contains("timed out"))
            return "Таймаут: проверьте интернет или смените WiFi/4G";
        if (msg.contains("UnknownHost"))
            return "Нет интернета или DNS ошибка";
        if (msg.contains("550") || msg.contains("spam"))
            return "Письмо отклонено как спам";
        return msg;
    }
}