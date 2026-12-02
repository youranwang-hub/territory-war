package territory.account;

import territory.account.AccountData.*;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Session tokens live only in server memory and expire independently of stored accounts. */
public final class AccountService {
    public record Session(User user,Instant expires){}
    private final Map<String,Session> sessions=new ConcurrentHashMap<>();
    private final SecureRandom random=new SecureRandom();
    private final AccountRepository repository;
    public AccountService(AccountRepository repository){this.repository=repository;}
    public AccountRepository repository(){return repository;}
    public String login(String username,char[] password)throws SQLException{
        User user=repository.authenticate(username,password);
        sessions.entrySet().removeIf(e->e.getValue().expires().isBefore(Instant.now()));
        byte[] bytes=new byte[32];random.nextBytes(bytes);String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token,new Session(user,Instant.now().plus(Duration.ofHours(8))));return token;
    }
    public User require(String token){
        Session s=sessions.get(token);
        if(s==null||!s.expires().isAfter(Instant.now())){sessions.remove(token);throw new IllegalArgumentException("登录已失效，请重新登录");}
        return s.user();
    }
    public void logout(String token){sessions.remove(token);}
}
