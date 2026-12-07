import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import reivajh06.archchess.architecture.domain.logic.GameDirector;
import reivajh06.archchess.architecture.domain.model.Color;
import reivajh06.archchess.architecture.domain.model.PieceType;
import reivajh06.archchess.architecture.domain.model.Tile;
import reivajh06.archchess.architecture.domain.model.game.GameConditions;
import reivajh06.archchess.architecture.domain.model.game.GameSession;
import reivajh06.archchess.architecture.domain.model.game.GameStatus;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PromotionStatusTest {

    @Test
    @DisplayName("Promoting to a queen that leaves the opponent with no legal moves ends the game in a draw")
    void promotionIntoStalemateIsADraw() {
        GameSession session = ChessTestSupport.sessionAt("8/6P1/8/8/8/8/2K5/k7 w - - 0 1");

        ChessTestSupport.playMove(session, "g7g8");
        assertEquals(GameStatus.ACTIVE, session.gameState().status(), "black can still play Ka2 while g8 is a pawn");
        assertEquals(Color.BLACK, session.gameState().turnColor());

        assertTrue(new GameDirector(session).promotePiece(new Tile("g8"), PieceType.QUEEN));

        assertTrue(GameConditions.onStalemate(session.gameState()), "fixture sanity: black is stalemated after g8=Q");
        assertEquals(GameStatus.DRAW, session.gameState().status());
    }

    private static Stream<Arguments> promotionMates() {
        return Stream.of(
                Arguments.of("white back-rank mate", "7k/P5pp/8/8/8/8/8/K7 w - - 0 1", "a7a8", "a8", Color.BLACK, GameStatus.WHITE_WIN),
                Arguments.of("black back-rank mate", "k7/8/8/8/8/8/p5PP/7K b - - 0 1", "a2a1", "a1", Color.WHITE, GameStatus.BLACK_WIN)
        );
    }

    @ParameterizedTest(name = "{0}: promoting to a queen wins the game")
    @MethodSource("promotionMates")
    void promotionIntoCheckmateWins(String label, String fen, String uci, String promotionTile,
                                    Color matedColor, GameStatus expected) {
        GameSession session = ChessTestSupport.sessionAt(fen);

        ChessTestSupport.playMove(session, uci);
        assertEquals(GameStatus.ACTIVE, session.gameState().status(), "the unpromoted pawn does not mate yet");

        assertTrue(new GameDirector(session).promotePiece(new Tile(promotionTile), PieceType.QUEEN));

        assertEquals(expected, session.gameState().status(), label);
        assertEquals(matedColor, session.gameState().checkedColor());
    }

    private static final String BACK_RANK = "7k/P5pp/8/8/8/8/8/K7 w - - 0 1";
    private static final String DIAGONAL = "8/4P3/7p/6pk/6pp/8/8/K7 w - - 0 1";

    private static Stream<Arguments> promotionChoices() {
        return Stream.of(
                Arguments.of("back rank", BACK_RANK, "a7a8", "a8", PieceType.QUEEN, GameStatus.WHITE_WIN),
                Arguments.of("back rank", BACK_RANK, "a7a8", "a8", PieceType.ROOK, GameStatus.WHITE_WIN),
                Arguments.of("back rank", BACK_RANK, "a7a8", "a8", PieceType.BISHOP, GameStatus.ACTIVE),
                Arguments.of("back rank", BACK_RANK, "a7a8", "a8", PieceType.KNIGHT, GameStatus.ACTIVE),
                Arguments.of("diagonal", DIAGONAL, "e7e8", "e8", PieceType.QUEEN, GameStatus.WHITE_WIN),
                Arguments.of("diagonal", DIAGONAL, "e7e8", "e8", PieceType.BISHOP, GameStatus.WHITE_WIN),
                Arguments.of("diagonal", DIAGONAL, "e7e8", "e8", PieceType.ROOK, GameStatus.ACTIVE),
                Arguments.of("diagonal", DIAGONAL, "e7e8", "e8", PieceType.KNIGHT, GameStatus.ACTIVE)
        );
    }

    @ParameterizedTest(name = "{0}: promoting to {4} gives {5}")
    @MethodSource("promotionChoices")
    void statusDependsOnThePromotedPiece(String label, String fen, String uci, String tile,
                                         PieceType choice, GameStatus expected) {
        GameSession session = ChessTestSupport.sessionAt(fen);

        ChessTestSupport.playMove(session, uci);
        assertEquals(GameStatus.ACTIVE, session.gameState().status(), "the unpromoted pawn does not mate yet");

        assertTrue(new GameDirector(session).promotePiece(new Tile(tile), choice));

        assertEquals(choice, session.gameState().board().pieceAt(new Tile(tile)).type());
        assertEquals(expected, session.gameState().status());
        assertEquals(expected == GameStatus.WHITE_WIN ? Color.BLACK : null, session.gameState().checkedColor());
    }

    @Test
    @DisplayName("Promoting with check but leaving an escape square keeps the game active")
    void promotionIntoEscapableCheckStaysActive() {
        GameSession session = ChessTestSupport.sessionAt("7k/P5p1/8/8/8/8/8/K7 w - - 0 1");

        ChessTestSupport.playMove(session, "a7a8");
        assertTrue(new GameDirector(session).promotePiece(new Tile("a8"), PieceType.QUEEN));

        assertEquals(GameStatus.ACTIVE, session.gameState().status(), "black can still escape to h7");
        assertEquals(Color.BLACK, session.gameState().checkedColor());
    }
}
