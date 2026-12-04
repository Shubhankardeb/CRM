import java.io.Serializable;

public class ChatMessage implements Serializable {
    private static final long serialVersionUID = 1L;
    
    public String sender;
    public String target; // e.g., "Dev Team" or "@alice"
    public String text;
    public byte[] fileBytes;
    public String fileName;

    public ChatMessage(String sender, String target, String text, byte[] fileBytes, String fileName) {
        this.sender = sender;
        this.target = target;
        this.text = text;
        this.fileBytes = fileBytes;
        this.fileName = fileName;
    }
}