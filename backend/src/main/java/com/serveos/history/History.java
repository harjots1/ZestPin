package com.serveos.history;

import java.time.Instant;
import java.util.List;

import com.serveos.account.SignedInUser;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// Remembers who added, changed or removed money entries (an audit log). It can only add rows.
@Service
public class History {

	static final int PAGE_SIZE = 50;

	public enum Subject {
		SALES, EXPENSE
	}

	public enum Action {
		ADDED, CHANGED, REMOVED
	}

	public record Entry(Long id, Instant happenedAt, String actorEmail, String actorRole, Action action,
			Subject subject, JsonNode oldValues, JsonNode newValues) {
	}

	private final JdbcClient jdbc;

	private final JsonMapper json;

	public History(JdbcClient jdbc, JsonMapper json) {
		this.jdbc = jdbc;
		this.json = json;
	}

	// Leave oldValues null for something new, and newValues null for something removed.
	// MANDATORY means it must join the caller's transaction, so the change and its history are saved together or not at all.
	@Transactional(propagation = Propagation.MANDATORY)
	public void record(Long restaurantId, SignedInUser actor, Subject subject, Object oldValues, Object newValues) {
		Action action = oldValues == null ? Action.ADDED : newValues == null ? Action.REMOVED : Action.CHANGED;
		jdbc.sql("""
				INSERT INTO audit_log (restaurant_id, actor_email, actor_role, action, subject, old_values, new_values)
				VALUES (:restaurantId, :email, :role, :action, :subject, CAST(:oldValues AS jsonb), CAST(:newValues AS jsonb))
				""")
			.param("restaurantId", restaurantId)
			.param("email", actor.getUsername())
			.param("role", actor.getRole().name())
			.param("action", action.name())
			.param("subject", subject.name())
			.param("oldValues", toJson(oldValues))
			.param("newValues", toJson(newValues))
			.update();
	}

	// Newest first. To get the next page, pass the id of the last entry you have.
	@Transactional(readOnly = true)
	public List<Entry> list(Long restaurantId, long beforeId) {
		return jdbc.sql("""
				SELECT * FROM audit_log
				WHERE restaurant_id = :restaurantId AND id < :beforeId
				ORDER BY id DESC
				LIMIT :size
				""")
			.param("restaurantId", restaurantId)
			.param("beforeId", beforeId)
			.param("size", PAGE_SIZE)
			.query((row, number) -> new Entry(row.getLong("id"), row.getTimestamp("happened_at").toInstant(),
					row.getString("actor_email"), row.getString("actor_role"),
					Action.valueOf(row.getString("action")), Subject.valueOf(row.getString("subject")),
					fromJson(row.getString("old_values")), fromJson(row.getString("new_values"))))
			.list();
	}

	private String toJson(Object values) {
		return values == null ? null : json.writeValueAsString(values);
	}

	private JsonNode fromJson(String text) {
		return text == null ? null : json.readTree(text);
	}

}
