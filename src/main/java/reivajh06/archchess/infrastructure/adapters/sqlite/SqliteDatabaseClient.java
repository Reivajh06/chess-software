package reivajh06.archchess.infrastructure.adapters.sqlite;

import org.jetbrains.annotations.NotNull;
import reivajh06.archchess.architecture.domain.model.Player;
import reivajh06.archchess.architecture.ports.database.UserDatabaseClient;
import reivajh06.archchess.infrastructure.adapters.sqlite.queries.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SqliteDatabaseClient implements UserDatabaseClient {

	private static final String JDBC_TAG = "jdbc:sqlite:";

	private final String databasePath;

	public SqliteDatabaseClient(String databasePath) {
		this.databasePath = databasePath;
	}

	@Override
	public void init() {
		execute(new SetConcurrentAccessSqliteQuery());
		execute(new SetTimeoutSqliteQuery());
		execute(new CreatePlayerTableSqliteQuery());
	}

	public <R> List<R> execute(Query<R> query) {
		try(Connection connection = DriverManager.getConnection(JDBC_TAG + databasePath)) {
			try(Statement statement = createStatement(query, connection)) {

				if(statement instanceof PreparedStatement) ((PreparedStatement) statement).execute();

				else statement.execute(query.body());

				return getStatementResult(query, statement);
			}
		} catch(SQLException e) {
			throw new DatabaseException("Error while executing query: %s".formatted(query), e);
		}
	}

	@NotNull
	private static <R> List<R> getStatementResult(Query<R> query, Statement statement) throws SQLException {
		try(ResultSet resultsPointer = statement.getResultSet()) {
			List<R> resultsList = new ArrayList<>();

			while(resultsPointer != null && resultsPointer.next()) {
				resultsList.add(query.map(resultsPointer));
			}
			return resultsList;
		}
	}

	private <R> Statement createStatement(Query<R> query, Connection connection) throws SQLException {
		if(query.params().isEmpty()) return connection.createStatement();

		PreparedStatement statement = connection.prepareStatement(query.body());
		for(int i = 0; i < query.params().size(); i++) {
			statement.setObject(i + 1, query.params().get(i));
		}

		return statement;
	}

	@Override
	public boolean playerExists(Player player) {
		return !execute(new GetPlayerSqliteQuery(player.username(), ShaEncoder.encode(player.password()))).isEmpty();
	}

	@Override
	public boolean usernameExists(String username) {
		return !execute(new GetPlayerSqliteQuery(username)).isEmpty();
	}

	@Override
	public void registerPlayer(Player player) {
		execute(new RegisterPlayerSqliteQuery(player));
	}

	@Override
	public void deletePlayer(Player player) {
		execute(new DeletePlayerSqliteQuery(player));
	}
}
