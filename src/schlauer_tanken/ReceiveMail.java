package schlauer_tanken;

import java.util.Properties;

import com.sun.mail.imap.IMAPFolder;

import jakarta.mail.*;
import jakarta.mail.event.MessageCountAdapter;
import jakarta.mail.event.MessageCountEvent;
import jakarta.mail.internet.InternetAddress;

public class ReceiveMail {

    private Store store;
    private Folder inbox;

    public void startListening() throws Exception {

        Properties props = new Properties();
        props.put("mail.store.protocol", "imap");
        props.put("mail.imap.host", "imap.gmail.com");
        props.put("mail.imap.port", "993");
        props.put("mail.imap.ssl.enable", "true");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(Main.username, Main.password);
            }
        });
        session.setDebug(false);

        store = session.getStore("imap");
        store.connect("imap.gmail.com", 993, Main.username, Main.password);

        inbox = store.getFolder("INBOX");
        inbox.open(Folder.READ_WRITE);

        System.out.println("Live Mail Listener gestartet...");

        inbox.addMessageCountListener(new MessageCountAdapter() {

            @Override
            public void messagesAdded(MessageCountEvent e) {
                try {
                    Message[] messages = e.getMessages();

                    for (Message msg : messages) {

                    	String from = ((InternetAddress) msg.getFrom()[0]).getAddress();
                    	String subject = msg.getSubject();
                    	String content = getTextFromMessage(msg);

                    	MailCommandHandler.handle(from, subject, content);
                        
                        msg.setFlag(Flags.Flag.SEEN, true);
                    }

                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });
        
        while (true) {
        	try {
                inbox.getMessageCount();
        	} catch (jakarta.mail.FolderClosedException e) {
        		System.err.println(e);
        	}
            Thread.sleep(3000);
        }
    }

    private String getTextFromMessage(Part part) throws Exception {

        if (part.isMimeType("text/plain")) {
            return part.getContent().toString();
        }

        if (part.isMimeType("text/html")) {
            String html = part.getContent().toString();
            return html.replaceAll("<[^>]*>", "");
        }

        if (part.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) part.getContent();

            for (int i = 0; i < multipart.getCount(); i++) {
                String result = getTextFromMessage(multipart.getBodyPart(i));
                if (result != null && !result.isEmpty()) {
                    return result;
                }
            }
        }

        return "";
    }

    public void stop() throws Exception {
        if (inbox != null) inbox.close(false);
        if (store != null) store.close();
    }
}