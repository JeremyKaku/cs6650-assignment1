
import com.fasterxml.jackson.annotation.JsonIgnore;

public class Message {
  public String userId;
  public String username;
  public String message;
  public String messageType;
  public String timestamp;
  
  @JsonIgnore
  public String roomId;
}
