package com.lab.repository.db;

import com.lab.domain.Message;
import com.lab.domain.User;
import com.lab.exceptions.RepositoryException;
import com.lab.repository.MessageRepository;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Keeps the messages in the tables messages and message_recipients.
 * The users of a loaded message have only the id and the names set.
 */
public class MessageDBRepository implements MessageRepository {

    private static final String SELECT_MESSAGES= """
            SELECT m.id , m.text, m.date,
                   s.id AS from_id ,s.first_name AS from_first_name ,s.last_name AS from_last_name,
                   t.id AS to_id ,t.first_name AS to_first_name , t.last_name AS to_last_name,
                   r.id AS reply_id , r.text AS reply_text , r.date AS reply_date,
                   rs.id AS reply_from_id , rs.first_name AS reply_from_first_name ,rs.last_name AS reply_from_last_name
            FROM messages m
            JOIN users s ON s.id = m.from_id
            JOIN message_recipients mr ON mr.message_id = m.id
            JOIN users t ON t.id = mr.to_id
            LEFT JOIN messages r ON r.id = m.reply_to
            LEFT JOIN users rs ON rs.id = r.from_id
            """;
    private static final String SELECT_ONE = SELECT_MESSAGES + "WHERE m.id = ? ORDER BY t.id";
    private static final String SELECT_CONVERSATION = SELECT_MESSAGES + """
            WHERE (m.from_id = ? AND EXISTS (SELECT 1 FROM message_recipients x WHERE x.message_id =m.id AND x.to_id = ?))
            OR (m.from_id = ? AND EXISTS (SELECT 1 FROM message_recipients x WHERE x.message_id = m.id AND x.to_id = ?))
            ORDER BY m.date , m.id ,t.id
            """;

    private final String url;
    private final String user;
    private final String password;

    public MessageDBRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public void save(Message message) {
        try(Connection connection = DriverManager.getConnection(url , user ,password)){
            connection.setAutoCommit(false);
            try{
                insertMessage(connection ,message);
                insertRecipients(connection,message);
                connection.commit();
            }catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }catch (SQLException e){
            throw new RepositoryException("Error while saving the message " + e.getMessage() , e);
        }
    }

    @Override
    public Optional<Message> findOne(Long id) {
        return select(SELECT_ONE , id).stream().findFirst();
    }

    @Override
    public List<Message> findConversation(Long firstUserId, Long secondUserId) {
        return select(SELECT_CONVERSATION , firstUserId , secondUserId ,secondUserId , firstUserId);
    }

    private void insertMessage(Connection connection , Message message) throws SQLException {
        String sql = "INSERT INTO messages(from_id ,text,date,reply_to) VALUES(?,?,?,?)";
        try(PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)){
            statement.setLong(1 , message.getFrom().getId());
            statement.setString(2 , message.getText());
            statement.setObject(3, message.getDate());
            statement.setObject(4 , message.getReply() == null ? null : message.getReply().getId() , Types.BIGINT);
            statement.executeUpdate();
            try(ResultSet keys = statement.getGeneratedKeys()){
                keys.next();
                message.setId(keys.getLong("id"));
            }
        }
    }

    private void insertRecipients(Connection connection, Message message) throws SQLException {
        String sql = "INSERT INTO message_recipients(message_id,to_id) VALUES(?,?)";
        try(PreparedStatement statement = connection.prepareStatement(sql)){
            for(User recipient : message.getTo()){
                statement.setLong(1 ,message.getId());
                statement.setLong(2,recipient.getId());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private List<Message> select(String sql, Long... parameters){
        try(Connection connection = DriverManager.getConnection(url , user, password);
            PreparedStatement statement = connection.prepareStatement(sql)){
            for(int i  = 0 ; i < parameters.length ; i++){
                statement.setLong(i+1 , parameters[i]);
            }
            try(ResultSet resultSet = statement.executeQuery()){
                return readMessages(resultSet);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Error while reading the messages " + e.getMessage(), e);
        }
    }

    private List<Message> readMessages(ResultSet resultSet) throws SQLException {
        List<Message> messages = new ArrayList<>();
        boolean hasRow = resultSet.next();
        while(hasRow){
            long id = resultSet.getLong("id");
            User from = readUser(resultSet, "from_");
            String text = resultSet.getString("text");
            LocalDateTime date = resultSet.getObject("date", LocalDateTime.class);
            Message reply = readReply(resultSet);
            List<User> to = new ArrayList<>();
            do{
                to.add(readUser(resultSet, "to_"));
                hasRow = resultSet.next();
            }while(hasRow && resultSet.getLong("id") == id);
            messages.add(new Message(id, from,to,text,date,reply));
        }
        return messages;
    }

    private Message readReply(ResultSet resultSet) throws SQLException {
        long id =resultSet.getLong("reply_id");
        if(resultSet.wasNull()){
            return null;
        }
        return new Message(id ,readUser(resultSet , "reply_from_") , List.of() , resultSet.getString("reply_text"),
                resultSet.getObject("reply_date" , LocalDateTime.class), null);
    }

    private User readUser(ResultSet resultSet , String prefix) throws SQLException {
        User user = new User(
                resultSet.getString(prefix+"first_name"),
                resultSet.getString(prefix+"last_name"),
                null,
                null,
                null
        );
        user.setId(resultSet.getLong(prefix+"id"));
        return user;
    }
}
