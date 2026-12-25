// Generated from SIDScoreParser.g4 by ANTLR 4.13.1
package net.resheim.sidscore.parser;
import org.antlr.v4.runtime.atn.*;
import org.antlr.v4.runtime.dfa.DFA;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.misc.*;
import org.antlr.v4.runtime.tree.*;
import java.util.List;
import java.util.Iterator;
import java.util.ArrayList;

@SuppressWarnings({"all", "warnings", "unchecked", "unused", "cast", "CheckReturnValue"})
public class SIDScoreParser extends Parser {
	static { RuntimeMetaData.checkVersion("4.13.1", RuntimeMetaData.VERSION); }

	protected static final DFA[] _decisionToDFA;
	protected static final PredictionContextCache _sharedContextCache =
		new PredictionContextCache();
	public static final int
		TITLE=1, AUTHOR=2, RELEASED=3, TEMPO=4, TIME=5, SYSTEM=6, TUNE=7, IMPORT=8,
		AS=9, TABLE=10, LOOP=11, HOLD=12, EFFECT=13, ANY=14, EFFECT_LENGTH=15,
		TICKS=16, PRIORITY=17, RESTART=18, IGNORE=19, STEAL=20, ATK=21, FRAME=22,
		TO=23, LINEAR=24, EXP=25, LOG=26, STEP=27, INSTR=28, VOICE=29, SWING=30,
		SYNC=31, RING=32, FILTER=33, FILTERROUTE=34, CUTOFF=35, RES=36, NOTEK=37,
		RESET=38, GATE=39, GATEMIN=40, RETRIGGER=41, LEGATO=42, LP=43, BP=44,
		HP=45, OFF=46, ON=47, PAL=48, NTSC=49, WAVE=50, ADSR=51, PW=52, HIPULSE=53,
		LOWPULSE=54, WAVESEQ=55, PWMIN=56, PWMAX=57, PWSWEEP=58, PWSEQ=59, FILTERSEQ=60,
		GATESEQ=61, PITCHSEQ=62, VIBRATO=63, PITCH=64, FREQ=65, ATTACK=66, DECAY=67,
		SUSTAIN=68, RELEASE=69, VOLUME=70, WAVEVAL=71, LEG_START=72, LEG_END=73,
		TUPLET_START=74, RBRACE=75, LBRACE=76, AT=77, LPAREN=78, AMP=79, GT=80,
		LT=81, COLON=82, EQ=83, COMMA=84, SLASH=85, PLUS=86, MINUS=87, REPEAT_END=88,
		OCTAVE=89, LENGTH=90, NOTE=91, REST=92, HIT=93, ID=94, INT=95, HEX=96,
		STRING=97, COMMENT=98, WS=99;
	public static final int
		RULE_file = 0, RULE_stmt = 1, RULE_titleStmt = 2, RULE_authorStmt = 3,
		RULE_releasedStmt = 4, RULE_tempoStmt = 5, RULE_timeStmt = 6, RULE_swingStmt = 7,
		RULE_systemStmt = 8, RULE_importStmt = 9, RULE_songBlock = 10, RULE_songStmt = 11,
		RULE_effectStmt = 12, RULE_effectBodyStmt = 13, RULE_effectVoiceStmt = 14,
		RULE_effectVoice = 15, RULE_effectLengthStmt = 16, RULE_effectPriorityStmt = 17,
		RULE_effectRetriggerStmt = 18, RULE_effectRetriggerMode = 19, RULE_effectStep = 20,
		RULE_effectTick = 21, RULE_effectGroup = 22, RULE_effectAssignment = 23,
		RULE_effectSweep = 24, RULE_effectSweepParam = 25, RULE_effectSweepValue = 26,
		RULE_effectSweepCurve = 27, RULE_numericValue = 28, RULE_instrStmt = 29,
		RULE_instrParam = 30, RULE_signedInt = 31, RULE_waveList = 32, RULE_onOff = 33,
		RULE_gateMode = 34, RULE_filterSpec = 35, RULE_filterList = 36, RULE_filterMode = 37,
		RULE_tableStmt = 38, RULE_tableStep = 39, RULE_tableValue = 40, RULE_tableDuration = 41,
		RULE_tableCtrl = 42, RULE_tableCtrlItem = 43, RULE_noteSpec = 44, RULE_voiceBlock = 45,
		RULE_voiceItem = 46, RULE_instrumentChange = 47, RULE_noteOrRestOrHit = 48,
		RULE_legatoScope = 49, RULE_tuplet = 50, RULE_repeat = 51, RULE_loopStmt = 52;
	private static String[] makeRuleNames() {
		return new String[] {
			"file", "stmt", "titleStmt", "authorStmt", "releasedStmt", "tempoStmt",
			"timeStmt", "swingStmt", "systemStmt", "importStmt", "songBlock", "songStmt",
			"effectStmt", "effectBodyStmt", "effectVoiceStmt", "effectVoice", "effectLengthStmt",
			"effectPriorityStmt", "effectRetriggerStmt", "effectRetriggerMode", "effectStep",
			"effectTick", "effectGroup", "effectAssignment", "effectSweep", "effectSweepParam",
			"effectSweepValue", "effectSweepCurve", "numericValue", "instrStmt",
			"instrParam", "signedInt", "waveList", "onOff", "gateMode", "filterSpec",
			"filterList", "filterMode", "tableStmt", "tableStep", "tableValue", "tableDuration",
			"tableCtrl", "tableCtrlItem", "noteSpec", "voiceBlock", "voiceItem",
			"instrumentChange", "noteOrRestOrHit", "legatoScope", "tuplet", "repeat",
			"loopStmt"
		};
	}
	public static final String[] ruleNames = makeRuleNames();

	private static String[] makeLiteralNames() {
		return new String[] {
			null, "'TITLE'", "'AUTHOR'", "'RELEASED'", "'TEMPO'", "'TIME'", "'SYSTEM'",
			"'TUNE'", "'IMPORT'", "'AS'", "'TABLE'", "'LOOP'", "'HOLD'", "'EFFECT'",
			"'ANY'", "'LENGTH'", "'TICKS'", "'PRIORITY'", "'RESTART'", "'IGNORE'",
			"'STEAL'", "'AT'", "'FRAME'", "'TO'", "'LINEAR'", "'EXP'", "'LOG'", "'STEP'",
			"'INSTR'", "'VOICE'", "'SWING'", "'SYNC'", "'RING'", "'FILTER'", "'FILTERROUTE'",
			"'CUTOFF'", "'RES'", "'NOTE'", "'RESET'", "'GATE'", "'GATEMIN'", "'RETRIGGER'",
			"'LEGATO'", "'LP'", "'BP'", "'HP'", "'OFF'", "'ON'", "'PAL'", "'NTSC'",
			"'WAVE'", "'ADSR'", "'PW'", "'HIPULSE'", "'LOWPULSE'", "'WAVESEQ'", "'PWMIN'",
			"'PWMAX'", "'PWSWEEP'", "'PWSEQ'", "'FILTERSEQ'", "'GATESEQ'", "'PITCHSEQ'",
			"'VIBRATO'", "'PITCH'", "'FREQ'", "'ATTACK'", "'DECAY'", "'SUSTAIN'",
			"'RELEASE'", "'VOLUME'", null, "'(leg)'", "'(end)'", "'T{'", "'}'", "'{'",
			"'@'", "'('", "'&'", "'>'", "'<'", "':'", "'='", "','", "'/'", "'+'",
			"'-'"
		};
	}
	private static final String[] _LITERAL_NAMES = makeLiteralNames();
	private static String[] makeSymbolicNames() {
		return new String[] {
			null, "TITLE", "AUTHOR", "RELEASED", "TEMPO", "TIME", "SYSTEM", "TUNE",
			"IMPORT", "AS", "TABLE", "LOOP", "HOLD", "EFFECT", "ANY", "EFFECT_LENGTH",
			"TICKS", "PRIORITY", "RESTART", "IGNORE", "STEAL", "ATK", "FRAME", "TO",
			"LINEAR", "EXP", "LOG", "STEP", "INSTR", "VOICE", "SWING", "SYNC", "RING",
			"FILTER", "FILTERROUTE", "CUTOFF", "RES", "NOTEK", "RESET", "GATE", "GATEMIN",
			"RETRIGGER", "LEGATO", "LP", "BP", "HP", "OFF", "ON", "PAL", "NTSC",
			"WAVE", "ADSR", "PW", "HIPULSE", "LOWPULSE", "WAVESEQ", "PWMIN", "PWMAX",
			"PWSWEEP", "PWSEQ", "FILTERSEQ", "GATESEQ", "PITCHSEQ", "VIBRATO", "PITCH",
			"FREQ", "ATTACK", "DECAY", "SUSTAIN", "RELEASE", "VOLUME", "WAVEVAL",
			"LEG_START", "LEG_END", "TUPLET_START", "RBRACE", "LBRACE", "AT", "LPAREN",
			"AMP", "GT", "LT", "COLON", "EQ", "COMMA", "SLASH", "PLUS", "MINUS",
			"REPEAT_END", "OCTAVE", "LENGTH", "NOTE", "REST", "HIT", "ID", "INT",
			"HEX", "STRING", "COMMENT", "WS"
		};
	}
	private static final String[] _SYMBOLIC_NAMES = makeSymbolicNames();
	public static final Vocabulary VOCABULARY = new VocabularyImpl(_LITERAL_NAMES, _SYMBOLIC_NAMES);

	/**
	 * @deprecated Use {@link #VOCABULARY} instead.
	 */
	@Deprecated
	public static final String[] tokenNames;
	static {
		tokenNames = new String[_SYMBOLIC_NAMES.length];
		for (int i = 0; i < tokenNames.length; i++) {
			tokenNames[i] = VOCABULARY.getLiteralName(i);
			if (tokenNames[i] == null) {
				tokenNames[i] = VOCABULARY.getSymbolicName(i);
			}

			if (tokenNames[i] == null) {
				tokenNames[i] = "<INVALID>";
			}
		}
	}

	@Override
	@Deprecated
	public String[] getTokenNames() {
		return tokenNames;
	}

	@Override

	public Vocabulary getVocabulary() {
		return VOCABULARY;
	}

	@Override
	public String getGrammarFileName() { return "SIDScoreParser.g4"; }

	@Override
	public String[] getRuleNames() { return ruleNames; }

	@Override
	public String getSerializedATN() { return _serializedATN; }

	@Override
	public ATN getATN() { return _ATN; }

	public SIDScoreParser(TokenStream input) {
		super(input);
		_interp = new ParserATNSimulator(this,_ATN,_decisionToDFA,_sharedContextCache);
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FileContext extends ParserRuleContext {
		public TerminalNode EOF() { return getToken(SIDScoreParser.EOF, 0); }
		public List<StmtContext> stmt() {
			return getRuleContexts(StmtContext.class);
		}
		public StmtContext stmt(int i) {
			return getRuleContext(StmtContext.class,i);
		}
		public FileContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_file; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterFile(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitFile(this);
		}
	}

	public final FileContext file() throws RecognitionException {
		FileContext _localctx = new FileContext(_ctx, getState());
		enterRule(_localctx, 0, RULE_file);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(109);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while ((((_la) & ~0x3f) == 0 && ((1L << _la) & 1879059966L) != 0)) {
				{
				{
				setState(106);
				stmt();
				}
				}
				setState(111);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(112);
			match(EOF);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class StmtContext extends ParserRuleContext {
		public TitleStmtContext titleStmt() {
			return getRuleContext(TitleStmtContext.class,0);
		}
		public AuthorStmtContext authorStmt() {
			return getRuleContext(AuthorStmtContext.class,0);
		}
		public ReleasedStmtContext releasedStmt() {
			return getRuleContext(ReleasedStmtContext.class,0);
		}
		public TempoStmtContext tempoStmt() {
			return getRuleContext(TempoStmtContext.class,0);
		}
		public TimeStmtContext timeStmt() {
			return getRuleContext(TimeStmtContext.class,0);
		}
		public LoopStmtContext loopStmt() {
			return getRuleContext(LoopStmtContext.class,0);
		}
		public SystemStmtContext systemStmt() {
			return getRuleContext(SystemStmtContext.class,0);
		}
		public ImportStmtContext importStmt() {
			return getRuleContext(ImportStmtContext.class,0);
		}
		public SongBlockContext songBlock() {
			return getRuleContext(SongBlockContext.class,0);
		}
		public TableStmtContext tableStmt() {
			return getRuleContext(TableStmtContext.class,0);
		}
		public EffectStmtContext effectStmt() {
			return getRuleContext(EffectStmtContext.class,0);
		}
		public InstrStmtContext instrStmt() {
			return getRuleContext(InstrStmtContext.class,0);
		}
		public SwingStmtContext swingStmt() {
			return getRuleContext(SwingStmtContext.class,0);
		}
		public VoiceBlockContext voiceBlock() {
			return getRuleContext(VoiceBlockContext.class,0);
		}
		public StmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_stmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitStmt(this);
		}
	}

	public final StmtContext stmt() throws RecognitionException {
		StmtContext _localctx = new StmtContext(_ctx, getState());
		enterRule(_localctx, 2, RULE_stmt);
		try {
			setState(128);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case TITLE:
				enterOuterAlt(_localctx, 1);
				{
				setState(114);
				titleStmt();
				}
				break;
			case AUTHOR:
				enterOuterAlt(_localctx, 2);
				{
				setState(115);
				authorStmt();
				}
				break;
			case RELEASED:
				enterOuterAlt(_localctx, 3);
				{
				setState(116);
				releasedStmt();
				}
				break;
			case TEMPO:
				enterOuterAlt(_localctx, 4);
				{
				setState(117);
				tempoStmt();
				}
				break;
			case TIME:
				enterOuterAlt(_localctx, 5);
				{
				setState(118);
				timeStmt();
				}
				break;
			case LOOP:
				enterOuterAlt(_localctx, 6);
				{
				setState(119);
				loopStmt();
				}
				break;
			case SYSTEM:
				enterOuterAlt(_localctx, 7);
				{
				setState(120);
				systemStmt();
				}
				break;
			case IMPORT:
				enterOuterAlt(_localctx, 8);
				{
				setState(121);
				importStmt();
				}
				break;
			case TUNE:
				enterOuterAlt(_localctx, 9);
				{
				setState(122);
				songBlock();
				}
				break;
			case TABLE:
				enterOuterAlt(_localctx, 10);
				{
				setState(123);
				tableStmt();
				}
				break;
			case EFFECT:
				enterOuterAlt(_localctx, 11);
				{
				setState(124);
				effectStmt();
				}
				break;
			case INSTR:
				enterOuterAlt(_localctx, 12);
				{
				setState(125);
				instrStmt();
				}
				break;
			case SWING:
				enterOuterAlt(_localctx, 13);
				{
				setState(126);
				swingStmt();
				}
				break;
			case VOICE:
				enterOuterAlt(_localctx, 14);
				{
				setState(127);
				voiceBlock();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TitleStmtContext extends ParserRuleContext {
		public TerminalNode TITLE() { return getToken(SIDScoreParser.TITLE, 0); }
		public TerminalNode STRING() { return getToken(SIDScoreParser.STRING, 0); }
		public TitleStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_titleStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterTitleStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitTitleStmt(this);
		}
	}

	public final TitleStmtContext titleStmt() throws RecognitionException {
		TitleStmtContext _localctx = new TitleStmtContext(_ctx, getState());
		enterRule(_localctx, 4, RULE_titleStmt);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(130);
			match(TITLE);
			setState(131);
			match(STRING);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class AuthorStmtContext extends ParserRuleContext {
		public TerminalNode AUTHOR() { return getToken(SIDScoreParser.AUTHOR, 0); }
		public TerminalNode STRING() { return getToken(SIDScoreParser.STRING, 0); }
		public AuthorStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_authorStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterAuthorStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitAuthorStmt(this);
		}
	}

	public final AuthorStmtContext authorStmt() throws RecognitionException {
		AuthorStmtContext _localctx = new AuthorStmtContext(_ctx, getState());
		enterRule(_localctx, 6, RULE_authorStmt);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(133);
			match(AUTHOR);
			setState(134);
			match(STRING);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ReleasedStmtContext extends ParserRuleContext {
		public TerminalNode RELEASED() { return getToken(SIDScoreParser.RELEASED, 0); }
		public TerminalNode STRING() { return getToken(SIDScoreParser.STRING, 0); }
		public ReleasedStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_releasedStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterReleasedStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitReleasedStmt(this);
		}
	}

	public final ReleasedStmtContext releasedStmt() throws RecognitionException {
		ReleasedStmtContext _localctx = new ReleasedStmtContext(_ctx, getState());
		enterRule(_localctx, 8, RULE_releasedStmt);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(136);
			match(RELEASED);
			setState(137);
			match(STRING);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TempoStmtContext extends ParserRuleContext {
		public TerminalNode TEMPO() { return getToken(SIDScoreParser.TEMPO, 0); }
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public TempoStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tempoStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterTempoStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitTempoStmt(this);
		}
	}

	public final TempoStmtContext tempoStmt() throws RecognitionException {
		TempoStmtContext _localctx = new TempoStmtContext(_ctx, getState());
		enterRule(_localctx, 10, RULE_tempoStmt);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(139);
			match(TEMPO);
			setState(140);
			match(INT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TimeStmtContext extends ParserRuleContext {
		public TerminalNode TIME() { return getToken(SIDScoreParser.TIME, 0); }
		public List<TerminalNode> INT() { return getTokens(SIDScoreParser.INT); }
		public TerminalNode INT(int i) {
			return getToken(SIDScoreParser.INT, i);
		}
		public TerminalNode SLASH() { return getToken(SIDScoreParser.SLASH, 0); }
		public TimeStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_timeStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterTimeStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitTimeStmt(this);
		}
	}

	public final TimeStmtContext timeStmt() throws RecognitionException {
		TimeStmtContext _localctx = new TimeStmtContext(_ctx, getState());
		enterRule(_localctx, 12, RULE_timeStmt);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(142);
			match(TIME);
			setState(143);
			match(INT);
			setState(144);
			match(SLASH);
			setState(145);
			match(INT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SwingStmtContext extends ParserRuleContext {
		public TerminalNode SWING() { return getToken(SIDScoreParser.SWING, 0); }
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public TerminalNode OFF() { return getToken(SIDScoreParser.OFF, 0); }
		public SwingStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_swingStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterSwingStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitSwingStmt(this);
		}
	}

	public final SwingStmtContext swingStmt() throws RecognitionException {
		SwingStmtContext _localctx = new SwingStmtContext(_ctx, getState());
		enterRule(_localctx, 14, RULE_swingStmt);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(147);
			match(SWING);
			setState(148);
			_la = _input.LA(1);
			if ( !(_la==OFF || _la==INT) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SystemStmtContext extends ParserRuleContext {
		public TerminalNode SYSTEM() { return getToken(SIDScoreParser.SYSTEM, 0); }
		public TerminalNode PAL() { return getToken(SIDScoreParser.PAL, 0); }
		public TerminalNode NTSC() { return getToken(SIDScoreParser.NTSC, 0); }
		public SystemStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_systemStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterSystemStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitSystemStmt(this);
		}
	}

	public final SystemStmtContext systemStmt() throws RecognitionException {
		SystemStmtContext _localctx = new SystemStmtContext(_ctx, getState());
		enterRule(_localctx, 16, RULE_systemStmt);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(150);
			match(SYSTEM);
			setState(151);
			_la = _input.LA(1);
			if ( !(_la==PAL || _la==NTSC) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ImportStmtContext extends ParserRuleContext {
		public TerminalNode IMPORT() { return getToken(SIDScoreParser.IMPORT, 0); }
		public TerminalNode STRING() { return getToken(SIDScoreParser.STRING, 0); }
		public TerminalNode AS() { return getToken(SIDScoreParser.AS, 0); }
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public ImportStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_importStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterImportStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitImportStmt(this);
		}
	}

	public final ImportStmtContext importStmt() throws RecognitionException {
		ImportStmtContext _localctx = new ImportStmtContext(_ctx, getState());
		enterRule(_localctx, 18, RULE_importStmt);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(153);
			match(IMPORT);
			setState(154);
			match(STRING);
			setState(155);
			match(AS);
			setState(156);
			match(INT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SongBlockContext extends ParserRuleContext {
		public TerminalNode TUNE() { return getToken(SIDScoreParser.TUNE, 0); }
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public TerminalNode LBRACE() { return getToken(SIDScoreParser.LBRACE, 0); }
		public TerminalNode RBRACE() { return getToken(SIDScoreParser.RBRACE, 0); }
		public List<SongStmtContext> songStmt() {
			return getRuleContexts(SongStmtContext.class);
		}
		public SongStmtContext songStmt(int i) {
			return getRuleContext(SongStmtContext.class,i);
		}
		public SongBlockContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_songBlock; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterSongBlock(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitSongBlock(this);
		}
	}

	public final SongBlockContext songBlock() throws RecognitionException {
		SongBlockContext _localctx = new SongBlockContext(_ctx, getState());
		enterRule(_localctx, 20, RULE_songBlock);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(158);
			match(TUNE);
			setState(159);
			match(INT);
			setState(160);
			match(LBRACE);
			setState(164);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while ((((_la) & ~0x3f) == 0 && ((1L << _la) & 1610623102L) != 0)) {
				{
				{
				setState(161);
				songStmt();
				}
				}
				setState(166);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(167);
			match(RBRACE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SongStmtContext extends ParserRuleContext {
		public TitleStmtContext titleStmt() {
			return getRuleContext(TitleStmtContext.class,0);
		}
		public AuthorStmtContext authorStmt() {
			return getRuleContext(AuthorStmtContext.class,0);
		}
		public ReleasedStmtContext releasedStmt() {
			return getRuleContext(ReleasedStmtContext.class,0);
		}
		public TempoStmtContext tempoStmt() {
			return getRuleContext(TempoStmtContext.class,0);
		}
		public TimeStmtContext timeStmt() {
			return getRuleContext(TimeStmtContext.class,0);
		}
		public LoopStmtContext loopStmt() {
			return getRuleContext(LoopStmtContext.class,0);
		}
		public SystemStmtContext systemStmt() {
			return getRuleContext(SystemStmtContext.class,0);
		}
		public SwingStmtContext swingStmt() {
			return getRuleContext(SwingStmtContext.class,0);
		}
		public EffectStmtContext effectStmt() {
			return getRuleContext(EffectStmtContext.class,0);
		}
		public VoiceBlockContext voiceBlock() {
			return getRuleContext(VoiceBlockContext.class,0);
		}
		public SongStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_songStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterSongStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitSongStmt(this);
		}
	}

	public final SongStmtContext songStmt() throws RecognitionException {
		SongStmtContext _localctx = new SongStmtContext(_ctx, getState());
		enterRule(_localctx, 22, RULE_songStmt);
		try {
			setState(179);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case TITLE:
				enterOuterAlt(_localctx, 1);
				{
				setState(169);
				titleStmt();
				}
				break;
			case AUTHOR:
				enterOuterAlt(_localctx, 2);
				{
				setState(170);
				authorStmt();
				}
				break;
			case RELEASED:
				enterOuterAlt(_localctx, 3);
				{
				setState(171);
				releasedStmt();
				}
				break;
			case TEMPO:
				enterOuterAlt(_localctx, 4);
				{
				setState(172);
				tempoStmt();
				}
				break;
			case TIME:
				enterOuterAlt(_localctx, 5);
				{
				setState(173);
				timeStmt();
				}
				break;
			case LOOP:
				enterOuterAlt(_localctx, 6);
				{
				setState(174);
				loopStmt();
				}
				break;
			case SYSTEM:
				enterOuterAlt(_localctx, 7);
				{
				setState(175);
				systemStmt();
				}
				break;
			case SWING:
				enterOuterAlt(_localctx, 8);
				{
				setState(176);
				swingStmt();
				}
				break;
			case EFFECT:
				enterOuterAlt(_localctx, 9);
				{
				setState(177);
				effectStmt();
				}
				break;
			case VOICE:
				enterOuterAlt(_localctx, 10);
				{
				setState(178);
				voiceBlock();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectStmtContext extends ParserRuleContext {
		public TerminalNode EFFECT() { return getToken(SIDScoreParser.EFFECT, 0); }
		public TerminalNode ID() { return getToken(SIDScoreParser.ID, 0); }
		public TerminalNode LBRACE() { return getToken(SIDScoreParser.LBRACE, 0); }
		public TerminalNode RBRACE() { return getToken(SIDScoreParser.RBRACE, 0); }
		public List<EffectBodyStmtContext> effectBodyStmt() {
			return getRuleContexts(EffectBodyStmtContext.class);
		}
		public EffectBodyStmtContext effectBodyStmt(int i) {
			return getRuleContext(EffectBodyStmtContext.class,i);
		}
		public EffectStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectStmt(this);
		}
	}

	public final EffectStmtContext effectStmt() throws RecognitionException {
		EffectStmtContext _localctx = new EffectStmtContext(_ctx, getState());
		enterRule(_localctx, 24, RULE_effectStmt);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(181);
			match(EFFECT);
			setState(182);
			match(ID);
			setState(183);
			match(LBRACE);
			setState(187);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (((((_la - 15)) & ~0x3f) == 0 && ((1L << (_la - 15)) & 71495709332816069L) != 0)) {
				{
				{
				setState(184);
				effectBodyStmt();
				}
				}
				setState(189);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(190);
			match(RBRACE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectBodyStmtContext extends ParserRuleContext {
		public EffectVoiceStmtContext effectVoiceStmt() {
			return getRuleContext(EffectVoiceStmtContext.class,0);
		}
		public EffectLengthStmtContext effectLengthStmt() {
			return getRuleContext(EffectLengthStmtContext.class,0);
		}
		public EffectPriorityStmtContext effectPriorityStmt() {
			return getRuleContext(EffectPriorityStmtContext.class,0);
		}
		public EffectRetriggerStmtContext effectRetriggerStmt() {
			return getRuleContext(EffectRetriggerStmtContext.class,0);
		}
		public EffectStepContext effectStep() {
			return getRuleContext(EffectStepContext.class,0);
		}
		public EffectBodyStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectBodyStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectBodyStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectBodyStmt(this);
		}
	}

	public final EffectBodyStmtContext effectBodyStmt() throws RecognitionException {
		EffectBodyStmtContext _localctx = new EffectBodyStmtContext(_ctx, getState());
		enterRule(_localctx, 26, RULE_effectBodyStmt);
		try {
			setState(197);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case VOICE:
				enterOuterAlt(_localctx, 1);
				{
				setState(192);
				effectVoiceStmt();
				}
				break;
			case EFFECT_LENGTH:
				enterOuterAlt(_localctx, 2);
				{
				setState(193);
				effectLengthStmt();
				}
				break;
			case PRIORITY:
				enterOuterAlt(_localctx, 3);
				{
				setState(194);
				effectPriorityStmt();
				}
				break;
			case RETRIGGER:
				enterOuterAlt(_localctx, 4);
				{
				setState(195);
				effectRetriggerStmt();
				}
				break;
			case ATK:
			case FRAME:
			case SYNC:
			case RING:
			case FILTER:
			case FILTERROUTE:
			case CUTOFF:
			case RES:
			case RESET:
			case GATE:
			case WAVE:
			case ADSR:
			case PW:
			case HIPULSE:
			case LOWPULSE:
			case PITCH:
			case FREQ:
			case ATTACK:
			case DECAY:
			case SUSTAIN:
			case RELEASE:
			case VOLUME:
				enterOuterAlt(_localctx, 5);
				{
				setState(196);
				effectStep();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectVoiceStmtContext extends ParserRuleContext {
		public TerminalNode VOICE() { return getToken(SIDScoreParser.VOICE, 0); }
		public EffectVoiceContext effectVoice() {
			return getRuleContext(EffectVoiceContext.class,0);
		}
		public EffectVoiceStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectVoiceStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectVoiceStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectVoiceStmt(this);
		}
	}

	public final EffectVoiceStmtContext effectVoiceStmt() throws RecognitionException {
		EffectVoiceStmtContext _localctx = new EffectVoiceStmtContext(_ctx, getState());
		enterRule(_localctx, 28, RULE_effectVoiceStmt);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(199);
			match(VOICE);
			setState(200);
			effectVoice();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectVoiceContext extends ParserRuleContext {
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public TerminalNode ANY() { return getToken(SIDScoreParser.ANY, 0); }
		public EffectVoiceContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectVoice; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectVoice(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectVoice(this);
		}
	}

	public final EffectVoiceContext effectVoice() throws RecognitionException {
		EffectVoiceContext _localctx = new EffectVoiceContext(_ctx, getState());
		enterRule(_localctx, 30, RULE_effectVoice);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(202);
			_la = _input.LA(1);
			if ( !(_la==ANY || _la==INT) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectLengthStmtContext extends ParserRuleContext {
		public TerminalNode EFFECT_LENGTH() { return getToken(SIDScoreParser.EFFECT_LENGTH, 0); }
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public TerminalNode TICKS() { return getToken(SIDScoreParser.TICKS, 0); }
		public EffectLengthStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectLengthStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectLengthStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectLengthStmt(this);
		}
	}

	public final EffectLengthStmtContext effectLengthStmt() throws RecognitionException {
		EffectLengthStmtContext _localctx = new EffectLengthStmtContext(_ctx, getState());
		enterRule(_localctx, 32, RULE_effectLengthStmt);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(204);
			match(EFFECT_LENGTH);
			setState(205);
			match(INT);
			setState(206);
			match(TICKS);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectPriorityStmtContext extends ParserRuleContext {
		public TerminalNode PRIORITY() { return getToken(SIDScoreParser.PRIORITY, 0); }
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public EffectPriorityStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectPriorityStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectPriorityStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectPriorityStmt(this);
		}
	}

	public final EffectPriorityStmtContext effectPriorityStmt() throws RecognitionException {
		EffectPriorityStmtContext _localctx = new EffectPriorityStmtContext(_ctx, getState());
		enterRule(_localctx, 34, RULE_effectPriorityStmt);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(208);
			match(PRIORITY);
			setState(209);
			match(INT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectRetriggerStmtContext extends ParserRuleContext {
		public TerminalNode RETRIGGER() { return getToken(SIDScoreParser.RETRIGGER, 0); }
		public EffectRetriggerModeContext effectRetriggerMode() {
			return getRuleContext(EffectRetriggerModeContext.class,0);
		}
		public EffectRetriggerStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectRetriggerStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectRetriggerStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectRetriggerStmt(this);
		}
	}

	public final EffectRetriggerStmtContext effectRetriggerStmt() throws RecognitionException {
		EffectRetriggerStmtContext _localctx = new EffectRetriggerStmtContext(_ctx, getState());
		enterRule(_localctx, 36, RULE_effectRetriggerStmt);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(211);
			match(RETRIGGER);
			setState(212);
			effectRetriggerMode();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectRetriggerModeContext extends ParserRuleContext {
		public TerminalNode RESTART() { return getToken(SIDScoreParser.RESTART, 0); }
		public TerminalNode IGNORE() { return getToken(SIDScoreParser.IGNORE, 0); }
		public TerminalNode STEAL() { return getToken(SIDScoreParser.STEAL, 0); }
		public EffectRetriggerModeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectRetriggerMode; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectRetriggerMode(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectRetriggerMode(this);
		}
	}

	public final EffectRetriggerModeContext effectRetriggerMode() throws RecognitionException {
		EffectRetriggerModeContext _localctx = new EffectRetriggerModeContext(_ctx, getState());
		enterRule(_localctx, 38, RULE_effectRetriggerMode);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(214);
			_la = _input.LA(1);
			if ( !((((_la) & ~0x3f) == 0 && ((1L << _la) & 1835008L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectStepContext extends ParserRuleContext {
		public EffectAssignmentContext effectAssignment() {
			return getRuleContext(EffectAssignmentContext.class,0);
		}
		public EffectTickContext effectTick() {
			return getRuleContext(EffectTickContext.class,0);
		}
		public EffectSweepContext effectSweep() {
			return getRuleContext(EffectSweepContext.class,0);
		}
		public EffectGroupContext effectGroup() {
			return getRuleContext(EffectGroupContext.class,0);
		}
		public EffectStepContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectStep; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectStep(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectStep(this);
		}
	}

	public final EffectStepContext effectStep() throws RecognitionException {
		EffectStepContext _localctx = new EffectStepContext(_ctx, getState());
		enterRule(_localctx, 40, RULE_effectStep);
		int _la;
		try {
			setState(222);
			_errHandler.sync(this);
			switch ( getInterpreter().adaptivePredict(_input,7,_ctx) ) {
			case 1:
				enterOuterAlt(_localctx, 1);
				{
				setState(216);
				effectAssignment();
				setState(218);
				_errHandler.sync(this);
				_la = _input.LA(1);
				if (_la==AT) {
					{
					setState(217);
					effectTick();
					}
				}

				}
				break;
			case 2:
				enterOuterAlt(_localctx, 2);
				{
				setState(220);
				effectSweep();
				}
				break;
			case 3:
				enterOuterAlt(_localctx, 3);
				{
				setState(221);
				effectGroup();
				}
				break;
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectTickContext extends ParserRuleContext {
		public TerminalNode AT() { return getToken(SIDScoreParser.AT, 0); }
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public EffectTickContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectTick; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectTick(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectTick(this);
		}
	}

	public final EffectTickContext effectTick() throws RecognitionException {
		EffectTickContext _localctx = new EffectTickContext(_ctx, getState());
		enterRule(_localctx, 42, RULE_effectTick);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(224);
			match(AT);
			setState(225);
			match(INT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectGroupContext extends ParserRuleContext {
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public TerminalNode LBRACE() { return getToken(SIDScoreParser.LBRACE, 0); }
		public TerminalNode RBRACE() { return getToken(SIDScoreParser.RBRACE, 0); }
		public TerminalNode ATK() { return getToken(SIDScoreParser.ATK, 0); }
		public TerminalNode FRAME() { return getToken(SIDScoreParser.FRAME, 0); }
		public List<EffectAssignmentContext> effectAssignment() {
			return getRuleContexts(EffectAssignmentContext.class);
		}
		public EffectAssignmentContext effectAssignment(int i) {
			return getRuleContext(EffectAssignmentContext.class,i);
		}
		public EffectGroupContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectGroup; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectGroup(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectGroup(this);
		}
	}

	public final EffectGroupContext effectGroup() throws RecognitionException {
		EffectGroupContext _localctx = new EffectGroupContext(_ctx, getState());
		enterRule(_localctx, 44, RULE_effectGroup);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(227);
			_la = _input.LA(1);
			if ( !(_la==ATK || _la==FRAME) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			setState(228);
			match(INT);
			setState(229);
			match(LBRACE);
			setState(233);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (((((_la - 31)) & ~0x3f) == 0 && ((1L << (_la - 31)) & 1090937946559L) != 0)) {
				{
				{
				setState(230);
				effectAssignment();
				}
				}
				setState(235);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(236);
			match(RBRACE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectAssignmentContext extends ParserRuleContext {
		public TerminalNode WAVE() { return getToken(SIDScoreParser.WAVE, 0); }
		public TerminalNode EQ() { return getToken(SIDScoreParser.EQ, 0); }
		public WaveListContext waveList() {
			return getRuleContext(WaveListContext.class,0);
		}
		public TerminalNode GATE() { return getToken(SIDScoreParser.GATE, 0); }
		public OnOffContext onOff() {
			return getRuleContext(OnOffContext.class,0);
		}
		public TerminalNode SYNC() { return getToken(SIDScoreParser.SYNC, 0); }
		public TerminalNode RING() { return getToken(SIDScoreParser.RING, 0); }
		public TerminalNode RESET() { return getToken(SIDScoreParser.RESET, 0); }
		public TerminalNode PITCH() { return getToken(SIDScoreParser.PITCH, 0); }
		public TerminalNode NOTE() { return getToken(SIDScoreParser.NOTE, 0); }
		public TerminalNode FREQ() { return getToken(SIDScoreParser.FREQ, 0); }
		public NumericValueContext numericValue() {
			return getRuleContext(NumericValueContext.class,0);
		}
		public TerminalNode PW() { return getToken(SIDScoreParser.PW, 0); }
		public TerminalNode HIPULSE() { return getToken(SIDScoreParser.HIPULSE, 0); }
		public TerminalNode LOWPULSE() { return getToken(SIDScoreParser.LOWPULSE, 0); }
		public TerminalNode ADSR() { return getToken(SIDScoreParser.ADSR, 0); }
		public List<TerminalNode> INT() { return getTokens(SIDScoreParser.INT); }
		public TerminalNode INT(int i) {
			return getToken(SIDScoreParser.INT, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(SIDScoreParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(SIDScoreParser.COMMA, i);
		}
		public TerminalNode ATTACK() { return getToken(SIDScoreParser.ATTACK, 0); }
		public TerminalNode DECAY() { return getToken(SIDScoreParser.DECAY, 0); }
		public TerminalNode SUSTAIN() { return getToken(SIDScoreParser.SUSTAIN, 0); }
		public TerminalNode RELEASE() { return getToken(SIDScoreParser.RELEASE, 0); }
		public TerminalNode FILTER() { return getToken(SIDScoreParser.FILTER, 0); }
		public FilterSpecContext filterSpec() {
			return getRuleContext(FilterSpecContext.class,0);
		}
		public TerminalNode FILTERROUTE() { return getToken(SIDScoreParser.FILTERROUTE, 0); }
		public TerminalNode CUTOFF() { return getToken(SIDScoreParser.CUTOFF, 0); }
		public TerminalNode RES() { return getToken(SIDScoreParser.RES, 0); }
		public TerminalNode VOLUME() { return getToken(SIDScoreParser.VOLUME, 0); }
		public EffectAssignmentContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectAssignment; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectAssignment(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectAssignment(this);
		}
	}

	public final EffectAssignmentContext effectAssignment() throws RecognitionException {
		EffectAssignmentContext _localctx = new EffectAssignmentContext(_ctx, getState());
		enterRule(_localctx, 46, RULE_effectAssignment);
		try {
			setState(302);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case WAVE:
				enterOuterAlt(_localctx, 1);
				{
				setState(238);
				match(WAVE);
				setState(239);
				match(EQ);
				setState(240);
				waveList();
				}
				break;
			case GATE:
				enterOuterAlt(_localctx, 2);
				{
				setState(241);
				match(GATE);
				setState(242);
				match(EQ);
				setState(243);
				onOff();
				}
				break;
			case SYNC:
				enterOuterAlt(_localctx, 3);
				{
				setState(244);
				match(SYNC);
				setState(245);
				match(EQ);
				setState(246);
				onOff();
				}
				break;
			case RING:
				enterOuterAlt(_localctx, 4);
				{
				setState(247);
				match(RING);
				setState(248);
				match(EQ);
				setState(249);
				onOff();
				}
				break;
			case RESET:
				enterOuterAlt(_localctx, 5);
				{
				setState(250);
				match(RESET);
				}
				break;
			case PITCH:
				enterOuterAlt(_localctx, 6);
				{
				setState(251);
				match(PITCH);
				setState(252);
				match(EQ);
				setState(253);
				match(NOTE);
				}
				break;
			case FREQ:
				enterOuterAlt(_localctx, 7);
				{
				setState(254);
				match(FREQ);
				setState(255);
				match(EQ);
				setState(256);
				numericValue();
				}
				break;
			case PW:
				enterOuterAlt(_localctx, 8);
				{
				setState(257);
				match(PW);
				setState(258);
				match(EQ);
				setState(259);
				numericValue();
				}
				break;
			case HIPULSE:
				enterOuterAlt(_localctx, 9);
				{
				setState(260);
				match(HIPULSE);
				setState(261);
				match(EQ);
				setState(262);
				numericValue();
				}
				break;
			case LOWPULSE:
				enterOuterAlt(_localctx, 10);
				{
				setState(263);
				match(LOWPULSE);
				setState(264);
				match(EQ);
				setState(265);
				numericValue();
				}
				break;
			case ADSR:
				enterOuterAlt(_localctx, 11);
				{
				setState(266);
				match(ADSR);
				setState(267);
				match(EQ);
				setState(268);
				match(INT);
				setState(269);
				match(COMMA);
				setState(270);
				match(INT);
				setState(271);
				match(COMMA);
				setState(272);
				match(INT);
				setState(273);
				match(COMMA);
				setState(274);
				match(INT);
				}
				break;
			case ATTACK:
				enterOuterAlt(_localctx, 12);
				{
				setState(275);
				match(ATTACK);
				setState(276);
				match(EQ);
				setState(277);
				match(INT);
				}
				break;
			case DECAY:
				enterOuterAlt(_localctx, 13);
				{
				setState(278);
				match(DECAY);
				setState(279);
				match(EQ);
				setState(280);
				match(INT);
				}
				break;
			case SUSTAIN:
				enterOuterAlt(_localctx, 14);
				{
				setState(281);
				match(SUSTAIN);
				setState(282);
				match(EQ);
				setState(283);
				match(INT);
				}
				break;
			case RELEASE:
				enterOuterAlt(_localctx, 15);
				{
				setState(284);
				match(RELEASE);
				setState(285);
				match(EQ);
				setState(286);
				match(INT);
				}
				break;
			case FILTER:
				enterOuterAlt(_localctx, 16);
				{
				setState(287);
				match(FILTER);
				setState(288);
				match(EQ);
				setState(289);
				filterSpec();
				}
				break;
			case FILTERROUTE:
				enterOuterAlt(_localctx, 17);
				{
				setState(290);
				match(FILTERROUTE);
				setState(291);
				match(EQ);
				setState(292);
				numericValue();
				}
				break;
			case CUTOFF:
				enterOuterAlt(_localctx, 18);
				{
				setState(293);
				match(CUTOFF);
				setState(294);
				match(EQ);
				setState(295);
				numericValue();
				}
				break;
			case RES:
				enterOuterAlt(_localctx, 19);
				{
				setState(296);
				match(RES);
				setState(297);
				match(EQ);
				setState(298);
				match(INT);
				}
				break;
			case VOLUME:
				enterOuterAlt(_localctx, 20);
				{
				setState(299);
				match(VOLUME);
				setState(300);
				match(EQ);
				setState(301);
				match(INT);
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectSweepContext extends ParserRuleContext {
		public EffectSweepParamContext effectSweepParam() {
			return getRuleContext(EffectSweepParamContext.class,0);
		}
		public List<EffectSweepValueContext> effectSweepValue() {
			return getRuleContexts(EffectSweepValueContext.class);
		}
		public EffectSweepValueContext effectSweepValue(int i) {
			return getRuleContext(EffectSweepValueContext.class,i);
		}
		public TerminalNode TO() { return getToken(SIDScoreParser.TO, 0); }
		public TerminalNode AT() { return getToken(SIDScoreParser.AT, 0); }
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public EffectSweepCurveContext effectSweepCurve() {
			return getRuleContext(EffectSweepCurveContext.class,0);
		}
		public EffectSweepContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectSweep; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectSweep(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectSweep(this);
		}
	}

	public final EffectSweepContext effectSweep() throws RecognitionException {
		EffectSweepContext _localctx = new EffectSweepContext(_ctx, getState());
		enterRule(_localctx, 48, RULE_effectSweep);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(304);
			effectSweepParam();
			setState(305);
			effectSweepValue();
			setState(306);
			match(TO);
			setState(307);
			effectSweepValue();
			setState(308);
			match(AT);
			setState(309);
			match(INT);
			setState(311);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if ((((_la) & ~0x3f) == 0 && ((1L << _la) & 251658240L) != 0)) {
				{
				setState(310);
				effectSweepCurve();
				}
			}

			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectSweepParamContext extends ParserRuleContext {
		public TerminalNode PITCH() { return getToken(SIDScoreParser.PITCH, 0); }
		public TerminalNode FREQ() { return getToken(SIDScoreParser.FREQ, 0); }
		public TerminalNode PW() { return getToken(SIDScoreParser.PW, 0); }
		public TerminalNode CUTOFF() { return getToken(SIDScoreParser.CUTOFF, 0); }
		public TerminalNode VOLUME() { return getToken(SIDScoreParser.VOLUME, 0); }
		public EffectSweepParamContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectSweepParam; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectSweepParam(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectSweepParam(this);
		}
	}

	public final EffectSweepParamContext effectSweepParam() throws RecognitionException {
		EffectSweepParamContext _localctx = new EffectSweepParamContext(_ctx, getState());
		enterRule(_localctx, 50, RULE_effectSweepParam);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(313);
			_la = _input.LA(1);
			if ( !(((((_la - 35)) & ~0x3f) == 0 && ((1L << (_la - 35)) & 35970482177L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectSweepValueContext extends ParserRuleContext {
		public TerminalNode NOTE() { return getToken(SIDScoreParser.NOTE, 0); }
		public NumericValueContext numericValue() {
			return getRuleContext(NumericValueContext.class,0);
		}
		public EffectSweepValueContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectSweepValue; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectSweepValue(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectSweepValue(this);
		}
	}

	public final EffectSweepValueContext effectSweepValue() throws RecognitionException {
		EffectSweepValueContext _localctx = new EffectSweepValueContext(_ctx, getState());
		enterRule(_localctx, 52, RULE_effectSweepValue);
		try {
			setState(317);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case NOTE:
				enterOuterAlt(_localctx, 1);
				{
				setState(315);
				match(NOTE);
				}
				break;
			case INT:
			case HEX:
				enterOuterAlt(_localctx, 2);
				{
				setState(316);
				numericValue();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectSweepCurveContext extends ParserRuleContext {
		public TerminalNode LINEAR() { return getToken(SIDScoreParser.LINEAR, 0); }
		public TerminalNode EXP() { return getToken(SIDScoreParser.EXP, 0); }
		public TerminalNode LOG() { return getToken(SIDScoreParser.LOG, 0); }
		public TerminalNode STEP() { return getToken(SIDScoreParser.STEP, 0); }
		public EffectSweepCurveContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectSweepCurve; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterEffectSweepCurve(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitEffectSweepCurve(this);
		}
	}

	public final EffectSweepCurveContext effectSweepCurve() throws RecognitionException {
		EffectSweepCurveContext _localctx = new EffectSweepCurveContext(_ctx, getState());
		enterRule(_localctx, 54, RULE_effectSweepCurve);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(319);
			_la = _input.LA(1);
			if ( !((((_la) & ~0x3f) == 0 && ((1L << _la) & 251658240L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class NumericValueContext extends ParserRuleContext {
		public TerminalNode HEX() { return getToken(SIDScoreParser.HEX, 0); }
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public NumericValueContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_numericValue; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterNumericValue(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitNumericValue(this);
		}
	}

	public final NumericValueContext numericValue() throws RecognitionException {
		NumericValueContext _localctx = new NumericValueContext(_ctx, getState());
		enterRule(_localctx, 56, RULE_numericValue);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(321);
			_la = _input.LA(1);
			if ( !(_la==INT || _la==HEX) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class InstrStmtContext extends ParserRuleContext {
		public TerminalNode INSTR() { return getToken(SIDScoreParser.INSTR, 0); }
		public TerminalNode ID() { return getToken(SIDScoreParser.ID, 0); }
		public TerminalNode STRING() { return getToken(SIDScoreParser.STRING, 0); }
		public List<InstrParamContext> instrParam() {
			return getRuleContexts(InstrParamContext.class);
		}
		public InstrParamContext instrParam(int i) {
			return getRuleContext(InstrParamContext.class,i);
		}
		public InstrStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_instrStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterInstrStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitInstrStmt(this);
		}
	}

	public final InstrStmtContext instrStmt() throws RecognitionException {
		InstrStmtContext _localctx = new InstrStmtContext(_ctx, getState());
		enterRule(_localctx, 58, RULE_instrStmt);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(323);
			match(INSTR);
			setState(324);
			match(ID);
			setState(331);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case STRING:
				{
				setState(325);
				match(STRING);
				}
				break;
			case SYNC:
			case RING:
			case FILTER:
			case CUTOFF:
			case RES:
			case GATE:
			case GATEMIN:
			case WAVE:
			case ADSR:
			case PW:
			case HIPULSE:
			case LOWPULSE:
			case WAVESEQ:
			case PWMIN:
			case PWMAX:
			case PWSWEEP:
			case PWSEQ:
			case FILTERSEQ:
			case GATESEQ:
			case PITCHSEQ:
			case VIBRATO:
				{
				setState(327);
				_errHandler.sync(this);
				_la = _input.LA(1);
				do {
					{
					{
					setState(326);
					instrParam();
					}
					}
					setState(329);
					_errHandler.sync(this);
					_la = _input.LA(1);
				} while ( (((_la) & ~0x3f) == 0 && ((1L << _la) & -1124132527800320L) != 0) );
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class InstrParamContext extends ParserRuleContext {
		public TerminalNode WAVE() { return getToken(SIDScoreParser.WAVE, 0); }
		public TerminalNode EQ() { return getToken(SIDScoreParser.EQ, 0); }
		public WaveListContext waveList() {
			return getRuleContext(WaveListContext.class,0);
		}
		public TerminalNode ADSR() { return getToken(SIDScoreParser.ADSR, 0); }
		public List<TerminalNode> INT() { return getTokens(SIDScoreParser.INT); }
		public TerminalNode INT(int i) {
			return getToken(SIDScoreParser.INT, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(SIDScoreParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(SIDScoreParser.COMMA, i);
		}
		public TerminalNode PW() { return getToken(SIDScoreParser.PW, 0); }
		public TerminalNode HEX() { return getToken(SIDScoreParser.HEX, 0); }
		public TerminalNode HIPULSE() { return getToken(SIDScoreParser.HIPULSE, 0); }
		public TerminalNode LOWPULSE() { return getToken(SIDScoreParser.LOWPULSE, 0); }
		public TerminalNode FILTER() { return getToken(SIDScoreParser.FILTER, 0); }
		public FilterSpecContext filterSpec() {
			return getRuleContext(FilterSpecContext.class,0);
		}
		public TerminalNode CUTOFF() { return getToken(SIDScoreParser.CUTOFF, 0); }
		public TerminalNode RES() { return getToken(SIDScoreParser.RES, 0); }
		public TerminalNode GATE() { return getToken(SIDScoreParser.GATE, 0); }
		public GateModeContext gateMode() {
			return getRuleContext(GateModeContext.class,0);
		}
		public TerminalNode GATEMIN() { return getToken(SIDScoreParser.GATEMIN, 0); }
		public TerminalNode WAVESEQ() { return getToken(SIDScoreParser.WAVESEQ, 0); }
		public TerminalNode ID() { return getToken(SIDScoreParser.ID, 0); }
		public TerminalNode PWMIN() { return getToken(SIDScoreParser.PWMIN, 0); }
		public TerminalNode PWMAX() { return getToken(SIDScoreParser.PWMAX, 0); }
		public TerminalNode PWSWEEP() { return getToken(SIDScoreParser.PWSWEEP, 0); }
		public SignedIntContext signedInt() {
			return getRuleContext(SignedIntContext.class,0);
		}
		public TerminalNode PWSEQ() { return getToken(SIDScoreParser.PWSEQ, 0); }
		public TerminalNode FILTERSEQ() { return getToken(SIDScoreParser.FILTERSEQ, 0); }
		public TerminalNode GATESEQ() { return getToken(SIDScoreParser.GATESEQ, 0); }
		public TerminalNode PITCHSEQ() { return getToken(SIDScoreParser.PITCHSEQ, 0); }
		public TerminalNode VIBRATO() { return getToken(SIDScoreParser.VIBRATO, 0); }
		public TerminalNode SYNC() { return getToken(SIDScoreParser.SYNC, 0); }
		public OnOffContext onOff() {
			return getRuleContext(OnOffContext.class,0);
		}
		public TerminalNode RING() { return getToken(SIDScoreParser.RING, 0); }
		public InstrParamContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_instrParam; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterInstrParam(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitInstrParam(this);
		}
	}

	public final InstrParamContext instrParam() throws RecognitionException {
		InstrParamContext _localctx = new InstrParamContext(_ctx, getState());
		enterRule(_localctx, 60, RULE_instrParam);
		int _la;
		try {
			setState(408);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case WAVE:
				enterOuterAlt(_localctx, 1);
				{
				setState(333);
				match(WAVE);
				setState(334);
				match(EQ);
				setState(335);
				waveList();
				}
				break;
			case ADSR:
				enterOuterAlt(_localctx, 2);
				{
				setState(336);
				match(ADSR);
				setState(337);
				match(EQ);
				setState(338);
				match(INT);
				setState(339);
				match(COMMA);
				setState(340);
				match(INT);
				setState(341);
				match(COMMA);
				setState(342);
				match(INT);
				setState(343);
				match(COMMA);
				setState(344);
				match(INT);
				}
				break;
			case PW:
				enterOuterAlt(_localctx, 3);
				{
				setState(345);
				match(PW);
				setState(346);
				match(EQ);
				setState(347);
				_la = _input.LA(1);
				if ( !(_la==INT || _la==HEX) ) {
				_errHandler.recoverInline(this);
				}
				else {
					if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
					_errHandler.reportMatch(this);
					consume();
				}
				}
				break;
			case HIPULSE:
				enterOuterAlt(_localctx, 4);
				{
				setState(348);
				match(HIPULSE);
				setState(349);
				match(EQ);
				setState(350);
				_la = _input.LA(1);
				if ( !(_la==INT || _la==HEX) ) {
				_errHandler.recoverInline(this);
				}
				else {
					if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
					_errHandler.reportMatch(this);
					consume();
				}
				}
				break;
			case LOWPULSE:
				enterOuterAlt(_localctx, 5);
				{
				setState(351);
				match(LOWPULSE);
				setState(352);
				match(EQ);
				setState(353);
				_la = _input.LA(1);
				if ( !(_la==INT || _la==HEX) ) {
				_errHandler.recoverInline(this);
				}
				else {
					if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
					_errHandler.reportMatch(this);
					consume();
				}
				}
				break;
			case FILTER:
				enterOuterAlt(_localctx, 6);
				{
				setState(354);
				match(FILTER);
				setState(355);
				match(EQ);
				setState(356);
				filterSpec();
				}
				break;
			case CUTOFF:
				enterOuterAlt(_localctx, 7);
				{
				setState(357);
				match(CUTOFF);
				setState(358);
				match(EQ);
				setState(359);
				_la = _input.LA(1);
				if ( !(_la==INT || _la==HEX) ) {
				_errHandler.recoverInline(this);
				}
				else {
					if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
					_errHandler.reportMatch(this);
					consume();
				}
				}
				break;
			case RES:
				enterOuterAlt(_localctx, 8);
				{
				setState(360);
				match(RES);
				setState(361);
				match(EQ);
				setState(362);
				match(INT);
				}
				break;
			case GATE:
				enterOuterAlt(_localctx, 9);
				{
				setState(363);
				match(GATE);
				setState(364);
				match(EQ);
				setState(365);
				gateMode();
				}
				break;
			case GATEMIN:
				enterOuterAlt(_localctx, 10);
				{
				setState(366);
				match(GATEMIN);
				setState(367);
				match(EQ);
				setState(368);
				match(INT);
				}
				break;
			case WAVESEQ:
				enterOuterAlt(_localctx, 11);
				{
				setState(369);
				match(WAVESEQ);
				setState(370);
				match(EQ);
				setState(371);
				match(ID);
				}
				break;
			case PWMIN:
				enterOuterAlt(_localctx, 12);
				{
				setState(372);
				match(PWMIN);
				setState(373);
				match(EQ);
				setState(374);
				_la = _input.LA(1);
				if ( !(_la==INT || _la==HEX) ) {
				_errHandler.recoverInline(this);
				}
				else {
					if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
					_errHandler.reportMatch(this);
					consume();
				}
				}
				break;
			case PWMAX:
				enterOuterAlt(_localctx, 13);
				{
				setState(375);
				match(PWMAX);
				setState(376);
				match(EQ);
				setState(377);
				_la = _input.LA(1);
				if ( !(_la==INT || _la==HEX) ) {
				_errHandler.recoverInline(this);
				}
				else {
					if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
					_errHandler.reportMatch(this);
					consume();
				}
				}
				break;
			case PWSWEEP:
				enterOuterAlt(_localctx, 14);
				{
				setState(378);
				match(PWSWEEP);
				setState(379);
				match(EQ);
				setState(380);
				signedInt();
				}
				break;
			case PWSEQ:
				enterOuterAlt(_localctx, 15);
				{
				setState(381);
				match(PWSEQ);
				setState(382);
				match(EQ);
				setState(383);
				match(ID);
				}
				break;
			case FILTERSEQ:
				enterOuterAlt(_localctx, 16);
				{
				setState(384);
				match(FILTERSEQ);
				setState(385);
				match(EQ);
				setState(386);
				match(ID);
				}
				break;
			case GATESEQ:
				enterOuterAlt(_localctx, 17);
				{
				setState(387);
				match(GATESEQ);
				setState(388);
				match(EQ);
				setState(389);
				match(ID);
				}
				break;
			case PITCHSEQ:
				enterOuterAlt(_localctx, 18);
				{
				setState(390);
				match(PITCHSEQ);
				setState(391);
				match(EQ);
				setState(392);
				match(ID);
				}
				break;
			case VIBRATO:
				enterOuterAlt(_localctx, 19);
				{
				setState(393);
				match(VIBRATO);
				setState(394);
				match(EQ);
				setState(395);
				match(INT);
				setState(396);
				match(COMMA);
				setState(397);
				match(INT);
				setState(398);
				match(COMMA);
				setState(399);
				match(INT);
				setState(400);
				match(COMMA);
				setState(401);
				match(INT);
				}
				break;
			case SYNC:
				enterOuterAlt(_localctx, 20);
				{
				setState(402);
				match(SYNC);
				setState(403);
				match(EQ);
				setState(404);
				onOff();
				}
				break;
			case RING:
				enterOuterAlt(_localctx, 21);
				{
				setState(405);
				match(RING);
				setState(406);
				match(EQ);
				setState(407);
				onOff();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SignedIntContext extends ParserRuleContext {
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public TerminalNode PLUS() { return getToken(SIDScoreParser.PLUS, 0); }
		public TerminalNode MINUS() { return getToken(SIDScoreParser.MINUS, 0); }
		public SignedIntContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_signedInt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterSignedInt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitSignedInt(this);
		}
	}

	public final SignedIntContext signedInt() throws RecognitionException {
		SignedIntContext _localctx = new SignedIntContext(_ctx, getState());
		enterRule(_localctx, 62, RULE_signedInt);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(411);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==PLUS || _la==MINUS) {
				{
				setState(410);
				_la = _input.LA(1);
				if ( !(_la==PLUS || _la==MINUS) ) {
				_errHandler.recoverInline(this);
				}
				else {
					if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
					_errHandler.reportMatch(this);
					consume();
				}
				}
			}

			setState(413);
			match(INT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class WaveListContext extends ParserRuleContext {
		public List<TerminalNode> WAVEVAL() { return getTokens(SIDScoreParser.WAVEVAL); }
		public TerminalNode WAVEVAL(int i) {
			return getToken(SIDScoreParser.WAVEVAL, i);
		}
		public List<TerminalNode> PLUS() { return getTokens(SIDScoreParser.PLUS); }
		public TerminalNode PLUS(int i) {
			return getToken(SIDScoreParser.PLUS, i);
		}
		public WaveListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_waveList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterWaveList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitWaveList(this);
		}
	}

	public final WaveListContext waveList() throws RecognitionException {
		WaveListContext _localctx = new WaveListContext(_ctx, getState());
		enterRule(_localctx, 64, RULE_waveList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(415);
			match(WAVEVAL);
			setState(420);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==PLUS) {
				{
				{
				setState(416);
				match(PLUS);
				setState(417);
				match(WAVEVAL);
				}
				}
				setState(422);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class OnOffContext extends ParserRuleContext {
		public TerminalNode ON() { return getToken(SIDScoreParser.ON, 0); }
		public TerminalNode OFF() { return getToken(SIDScoreParser.OFF, 0); }
		public OnOffContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_onOff; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterOnOff(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitOnOff(this);
		}
	}

	public final OnOffContext onOff() throws RecognitionException {
		OnOffContext _localctx = new OnOffContext(_ctx, getState());
		enterRule(_localctx, 66, RULE_onOff);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(423);
			_la = _input.LA(1);
			if ( !(_la==OFF || _la==ON) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class GateModeContext extends ParserRuleContext {
		public TerminalNode RETRIGGER() { return getToken(SIDScoreParser.RETRIGGER, 0); }
		public TerminalNode LEGATO() { return getToken(SIDScoreParser.LEGATO, 0); }
		public GateModeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_gateMode; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterGateMode(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitGateMode(this);
		}
	}

	public final GateModeContext gateMode() throws RecognitionException {
		GateModeContext _localctx = new GateModeContext(_ctx, getState());
		enterRule(_localctx, 68, RULE_gateMode);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(425);
			_la = _input.LA(1);
			if ( !(_la==RETRIGGER || _la==LEGATO) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FilterSpecContext extends ParserRuleContext {
		public TerminalNode OFF() { return getToken(SIDScoreParser.OFF, 0); }
		public FilterListContext filterList() {
			return getRuleContext(FilterListContext.class,0);
		}
		public FilterSpecContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_filterSpec; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterFilterSpec(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitFilterSpec(this);
		}
	}

	public final FilterSpecContext filterSpec() throws RecognitionException {
		FilterSpecContext _localctx = new FilterSpecContext(_ctx, getState());
		enterRule(_localctx, 70, RULE_filterSpec);
		try {
			setState(429);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case OFF:
				enterOuterAlt(_localctx, 1);
				{
				setState(427);
				match(OFF);
				}
				break;
			case LP:
			case BP:
			case HP:
				enterOuterAlt(_localctx, 2);
				{
				setState(428);
				filterList();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FilterListContext extends ParserRuleContext {
		public List<FilterModeContext> filterMode() {
			return getRuleContexts(FilterModeContext.class);
		}
		public FilterModeContext filterMode(int i) {
			return getRuleContext(FilterModeContext.class,i);
		}
		public List<TerminalNode> PLUS() { return getTokens(SIDScoreParser.PLUS); }
		public TerminalNode PLUS(int i) {
			return getToken(SIDScoreParser.PLUS, i);
		}
		public FilterListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_filterList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterFilterList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitFilterList(this);
		}
	}

	public final FilterListContext filterList() throws RecognitionException {
		FilterListContext _localctx = new FilterListContext(_ctx, getState());
		enterRule(_localctx, 72, RULE_filterList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(431);
			filterMode();
			setState(436);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==PLUS) {
				{
				{
				setState(432);
				match(PLUS);
				setState(433);
				filterMode();
				}
				}
				setState(438);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FilterModeContext extends ParserRuleContext {
		public TerminalNode LP() { return getToken(SIDScoreParser.LP, 0); }
		public TerminalNode BP() { return getToken(SIDScoreParser.BP, 0); }
		public TerminalNode HP() { return getToken(SIDScoreParser.HP, 0); }
		public FilterModeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_filterMode; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterFilterMode(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitFilterMode(this);
		}
	}

	public final FilterModeContext filterMode() throws RecognitionException {
		FilterModeContext _localctx = new FilterModeContext(_ctx, getState());
		enterRule(_localctx, 74, RULE_filterMode);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(439);
			_la = _input.LA(1);
			if ( !((((_la) & ~0x3f) == 0 && ((1L << _la) & 61572651155456L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TableStmtContext extends ParserRuleContext {
		public TerminalNode TABLE() { return getToken(SIDScoreParser.TABLE, 0); }
		public List<TerminalNode> ID() { return getTokens(SIDScoreParser.ID); }
		public TerminalNode ID(int i) {
			return getToken(SIDScoreParser.ID, i);
		}
		public TerminalNode LBRACE() { return getToken(SIDScoreParser.LBRACE, 0); }
		public TerminalNode RBRACE() { return getToken(SIDScoreParser.RBRACE, 0); }
		public List<TableStepContext> tableStep() {
			return getRuleContexts(TableStepContext.class);
		}
		public TableStepContext tableStep(int i) {
			return getRuleContext(TableStepContext.class,i);
		}
		public TableStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tableStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterTableStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitTableStmt(this);
		}
	}

	public final TableStmtContext tableStmt() throws RecognitionException {
		TableStmtContext _localctx = new TableStmtContext(_ctx, getState());
		enterRule(_localctx, 76, RULE_tableStmt);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(441);
			match(TABLE);
			setState(442);
			match(ID);
			setState(443);
			match(ID);
			setState(444);
			match(LBRACE);
			setState(448);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while ((((_la) & ~0x3f) == 0 && ((1L << _la) & 1337974654502912L) != 0) || ((((_la - 71)) & ~0x3f) == 0 && ((1L << (_la - 71)) & 50429953L) != 0)) {
				{
				{
				setState(445);
				tableStep();
				}
				}
				setState(450);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(451);
			match(RBRACE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TableStepContext extends ParserRuleContext {
		public TableValueContext tableValue() {
			return getRuleContext(TableValueContext.class,0);
		}
		public TerminalNode AT() { return getToken(SIDScoreParser.AT, 0); }
		public TableDurationContext tableDuration() {
			return getRuleContext(TableDurationContext.class,0);
		}
		public TerminalNode HOLD() { return getToken(SIDScoreParser.HOLD, 0); }
		public TableCtrlContext tableCtrl() {
			return getRuleContext(TableCtrlContext.class,0);
		}
		public TerminalNode LOOP() { return getToken(SIDScoreParser.LOOP, 0); }
		public TableStepContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tableStep; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterTableStep(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitTableStep(this);
		}
	}

	public final TableStepContext tableStep() throws RecognitionException {
		TableStepContext _localctx = new TableStepContext(_ctx, getState());
		enterRule(_localctx, 78, RULE_tableStep);
		try {
			setState(468);
			_errHandler.sync(this);
			switch ( getInterpreter().adaptivePredict(_input,20,_ctx) ) {
			case 1:
				enterOuterAlt(_localctx, 1);
				{
				setState(453);
				tableValue();
				setState(454);
				match(AT);
				setState(455);
				tableDuration();
				}
				break;
			case 2:
				enterOuterAlt(_localctx, 2);
				{
				setState(457);
				tableValue();
				setState(458);
				match(HOLD);
				}
				break;
			case 3:
				enterOuterAlt(_localctx, 3);
				{
				setState(460);
				tableCtrl();
				setState(461);
				match(AT);
				setState(462);
				tableDuration();
				}
				break;
			case 4:
				enterOuterAlt(_localctx, 4);
				{
				setState(464);
				tableCtrl();
				setState(465);
				match(HOLD);
				}
				break;
			case 5:
				enterOuterAlt(_localctx, 5);
				{
				setState(467);
				match(LOOP);
				}
				break;
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TableValueContext extends ParserRuleContext {
		public WaveListContext waveList() {
			return getRuleContext(WaveListContext.class,0);
		}
		public TerminalNode ON() { return getToken(SIDScoreParser.ON, 0); }
		public TerminalNode OFF() { return getToken(SIDScoreParser.OFF, 0); }
		public TerminalNode HEX() { return getToken(SIDScoreParser.HEX, 0); }
		public SignedIntContext signedInt() {
			return getRuleContext(SignedIntContext.class,0);
		}
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public TableValueContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tableValue; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterTableValue(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitTableValue(this);
		}
	}

	public final TableValueContext tableValue() throws RecognitionException {
		TableValueContext _localctx = new TableValueContext(_ctx, getState());
		enterRule(_localctx, 80, RULE_tableValue);
		try {
			setState(476);
			_errHandler.sync(this);
			switch ( getInterpreter().adaptivePredict(_input,21,_ctx) ) {
			case 1:
				enterOuterAlt(_localctx, 1);
				{
				setState(470);
				waveList();
				}
				break;
			case 2:
				enterOuterAlt(_localctx, 2);
				{
				setState(471);
				match(ON);
				}
				break;
			case 3:
				enterOuterAlt(_localctx, 3);
				{
				setState(472);
				match(OFF);
				}
				break;
			case 4:
				enterOuterAlt(_localctx, 4);
				{
				setState(473);
				match(HEX);
				}
				break;
			case 5:
				enterOuterAlt(_localctx, 5);
				{
				setState(474);
				signedInt();
				}
				break;
			case 6:
				enterOuterAlt(_localctx, 6);
				{
				setState(475);
				match(INT);
				}
				break;
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TableDurationContext extends ParserRuleContext {
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public TerminalNode HOLD() { return getToken(SIDScoreParser.HOLD, 0); }
		public TableDurationContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tableDuration; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterTableDuration(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitTableDuration(this);
		}
	}

	public final TableDurationContext tableDuration() throws RecognitionException {
		TableDurationContext _localctx = new TableDurationContext(_ctx, getState());
		enterRule(_localctx, 82, RULE_tableDuration);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(478);
			_la = _input.LA(1);
			if ( !(_la==HOLD || _la==INT) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TableCtrlContext extends ParserRuleContext {
		public List<TableCtrlItemContext> tableCtrlItem() {
			return getRuleContexts(TableCtrlItemContext.class);
		}
		public TableCtrlItemContext tableCtrlItem(int i) {
			return getRuleContext(TableCtrlItemContext.class,i);
		}
		public TableCtrlContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tableCtrl; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterTableCtrl(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitTableCtrl(this);
		}
	}

	public final TableCtrlContext tableCtrl() throws RecognitionException {
		TableCtrlContext _localctx = new TableCtrlContext(_ctx, getState());
		enterRule(_localctx, 84, RULE_tableCtrl);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(481);
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(480);
				tableCtrlItem();
				}
				}
				setState(483);
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( (((_la) & ~0x3f) == 0 && ((1L << _la) & 1126868421967872L) != 0) );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TableCtrlItemContext extends ParserRuleContext {
		public TerminalNode WAVE() { return getToken(SIDScoreParser.WAVE, 0); }
		public TerminalNode EQ() { return getToken(SIDScoreParser.EQ, 0); }
		public WaveListContext waveList() {
			return getRuleContext(WaveListContext.class,0);
		}
		public TerminalNode NOTEK() { return getToken(SIDScoreParser.NOTEK, 0); }
		public NoteSpecContext noteSpec() {
			return getRuleContext(NoteSpecContext.class,0);
		}
		public TerminalNode GATE() { return getToken(SIDScoreParser.GATE, 0); }
		public OnOffContext onOff() {
			return getRuleContext(OnOffContext.class,0);
		}
		public TerminalNode RING() { return getToken(SIDScoreParser.RING, 0); }
		public TerminalNode SYNC() { return getToken(SIDScoreParser.SYNC, 0); }
		public TerminalNode RESET() { return getToken(SIDScoreParser.RESET, 0); }
		public TableCtrlItemContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tableCtrlItem; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterTableCtrlItem(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitTableCtrlItem(this);
		}
	}

	public final TableCtrlItemContext tableCtrlItem() throws RecognitionException {
		TableCtrlItemContext _localctx = new TableCtrlItemContext(_ctx, getState());
		enterRule(_localctx, 86, RULE_tableCtrlItem);
		try {
			setState(501);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case WAVE:
				enterOuterAlt(_localctx, 1);
				{
				setState(485);
				match(WAVE);
				setState(486);
				match(EQ);
				setState(487);
				waveList();
				}
				break;
			case NOTEK:
				enterOuterAlt(_localctx, 2);
				{
				setState(488);
				match(NOTEK);
				setState(489);
				match(EQ);
				setState(490);
				noteSpec();
				}
				break;
			case GATE:
				enterOuterAlt(_localctx, 3);
				{
				setState(491);
				match(GATE);
				setState(492);
				match(EQ);
				setState(493);
				onOff();
				}
				break;
			case RING:
				enterOuterAlt(_localctx, 4);
				{
				setState(494);
				match(RING);
				setState(495);
				match(EQ);
				setState(496);
				onOff();
				}
				break;
			case SYNC:
				enterOuterAlt(_localctx, 5);
				{
				setState(497);
				match(SYNC);
				setState(498);
				match(EQ);
				setState(499);
				onOff();
				}
				break;
			case RESET:
				enterOuterAlt(_localctx, 6);
				{
				setState(500);
				match(RESET);
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class NoteSpecContext extends ParserRuleContext {
		public TerminalNode NOTE() { return getToken(SIDScoreParser.NOTE, 0); }
		public SignedIntContext signedInt() {
			return getRuleContext(SignedIntContext.class,0);
		}
		public TerminalNode OFF() { return getToken(SIDScoreParser.OFF, 0); }
		public NoteSpecContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_noteSpec; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterNoteSpec(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitNoteSpec(this);
		}
	}

	public final NoteSpecContext noteSpec() throws RecognitionException {
		NoteSpecContext _localctx = new NoteSpecContext(_ctx, getState());
		enterRule(_localctx, 88, RULE_noteSpec);
		try {
			setState(506);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case NOTE:
				enterOuterAlt(_localctx, 1);
				{
				setState(503);
				match(NOTE);
				}
				break;
			case PLUS:
			case MINUS:
			case INT:
				enterOuterAlt(_localctx, 2);
				{
				setState(504);
				signedInt();
				}
				break;
			case OFF:
				enterOuterAlt(_localctx, 3);
				{
				setState(505);
				match(OFF);
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class VoiceBlockContext extends ParserRuleContext {
		public TerminalNode VOICE() { return getToken(SIDScoreParser.VOICE, 0); }
		public TerminalNode INT() { return getToken(SIDScoreParser.INT, 0); }
		public TerminalNode ID() { return getToken(SIDScoreParser.ID, 0); }
		public TerminalNode COLON() { return getToken(SIDScoreParser.COLON, 0); }
		public List<VoiceItemContext> voiceItem() {
			return getRuleContexts(VoiceItemContext.class);
		}
		public VoiceItemContext voiceItem(int i) {
			return getRuleContext(VoiceItemContext.class,i);
		}
		public VoiceBlockContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_voiceBlock; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterVoiceBlock(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitVoiceBlock(this);
		}
	}

	public final VoiceBlockContext voiceBlock() throws RecognitionException {
		VoiceBlockContext _localctx = new VoiceBlockContext(_ctx, getState());
		enterRule(_localctx, 90, RULE_voiceBlock);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(508);
			match(VOICE);
			setState(509);
			match(INT);
			setState(510);
			match(ID);
			setState(511);
			match(COLON);
			setState(515);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,25,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(512);
					voiceItem();
					}
					}
				}
				setState(517);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,25,_ctx);
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class VoiceItemContext extends ParserRuleContext {
		public TerminalNode OCTAVE() { return getToken(SIDScoreParser.OCTAVE, 0); }
		public TerminalNode LENGTH() { return getToken(SIDScoreParser.LENGTH, 0); }
		public TerminalNode GT() { return getToken(SIDScoreParser.GT, 0); }
		public TerminalNode LT() { return getToken(SIDScoreParser.LT, 0); }
		public SwingStmtContext swingStmt() {
			return getRuleContext(SwingStmtContext.class,0);
		}
		public TempoStmtContext tempoStmt() {
			return getRuleContext(TempoStmtContext.class,0);
		}
		public InstrumentChangeContext instrumentChange() {
			return getRuleContext(InstrumentChangeContext.class,0);
		}
		public NoteOrRestOrHitContext noteOrRestOrHit() {
			return getRuleContext(NoteOrRestOrHitContext.class,0);
		}
		public TerminalNode AMP() { return getToken(SIDScoreParser.AMP, 0); }
		public LegatoScopeContext legatoScope() {
			return getRuleContext(LegatoScopeContext.class,0);
		}
		public TupletContext tuplet() {
			return getRuleContext(TupletContext.class,0);
		}
		public RepeatContext repeat() {
			return getRuleContext(RepeatContext.class,0);
		}
		public VoiceItemContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_voiceItem; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterVoiceItem(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitVoiceItem(this);
		}
	}

	public final VoiceItemContext voiceItem() throws RecognitionException {
		VoiceItemContext _localctx = new VoiceItemContext(_ctx, getState());
		enterRule(_localctx, 92, RULE_voiceItem);
		try {
			setState(530);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case OCTAVE:
				enterOuterAlt(_localctx, 1);
				{
				setState(518);
				match(OCTAVE);
				}
				break;
			case LENGTH:
				enterOuterAlt(_localctx, 2);
				{
				setState(519);
				match(LENGTH);
				}
				break;
			case GT:
				enterOuterAlt(_localctx, 3);
				{
				setState(520);
				match(GT);
				}
				break;
			case LT:
				enterOuterAlt(_localctx, 4);
				{
				setState(521);
				match(LT);
				}
				break;
			case SWING:
				enterOuterAlt(_localctx, 5);
				{
				setState(522);
				swingStmt();
				}
				break;
			case TEMPO:
				enterOuterAlt(_localctx, 6);
				{
				setState(523);
				tempoStmt();
				}
				break;
			case INSTR:
			case ID:
				enterOuterAlt(_localctx, 7);
				{
				setState(524);
				instrumentChange();
				}
				break;
			case NOTE:
			case REST:
			case HIT:
				enterOuterAlt(_localctx, 8);
				{
				setState(525);
				noteOrRestOrHit();
				}
				break;
			case AMP:
				enterOuterAlt(_localctx, 9);
				{
				setState(526);
				match(AMP);
				}
				break;
			case LEG_START:
				enterOuterAlt(_localctx, 10);
				{
				setState(527);
				legatoScope();
				}
				break;
			case TUPLET_START:
				enterOuterAlt(_localctx, 11);
				{
				setState(528);
				tuplet();
				}
				break;
			case LPAREN:
				enterOuterAlt(_localctx, 12);
				{
				setState(529);
				repeat();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class InstrumentChangeContext extends ParserRuleContext {
		public TerminalNode ID() { return getToken(SIDScoreParser.ID, 0); }
		public TerminalNode INSTR() { return getToken(SIDScoreParser.INSTR, 0); }
		public TerminalNode EQ() { return getToken(SIDScoreParser.EQ, 0); }
		public InstrumentChangeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_instrumentChange; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterInstrumentChange(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitInstrumentChange(this);
		}
	}

	public final InstrumentChangeContext instrumentChange() throws RecognitionException {
		InstrumentChangeContext _localctx = new InstrumentChangeContext(_ctx, getState());
		enterRule(_localctx, 94, RULE_instrumentChange);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(534);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==INSTR) {
				{
				setState(532);
				match(INSTR);
				setState(533);
				match(EQ);
				}
			}

			setState(536);
			match(ID);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class NoteOrRestOrHitContext extends ParserRuleContext {
		public TerminalNode NOTE() { return getToken(SIDScoreParser.NOTE, 0); }
		public TerminalNode REST() { return getToken(SIDScoreParser.REST, 0); }
		public TerminalNode HIT() { return getToken(SIDScoreParser.HIT, 0); }
		public NoteOrRestOrHitContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_noteOrRestOrHit; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterNoteOrRestOrHit(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitNoteOrRestOrHit(this);
		}
	}

	public final NoteOrRestOrHitContext noteOrRestOrHit() throws RecognitionException {
		NoteOrRestOrHitContext _localctx = new NoteOrRestOrHitContext(_ctx, getState());
		enterRule(_localctx, 96, RULE_noteOrRestOrHit);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(538);
			_la = _input.LA(1);
			if ( !(((((_la - 91)) & ~0x3f) == 0 && ((1L << (_la - 91)) & 7L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class LegatoScopeContext extends ParserRuleContext {
		public TerminalNode LEG_START() { return getToken(SIDScoreParser.LEG_START, 0); }
		public TerminalNode LEG_END() { return getToken(SIDScoreParser.LEG_END, 0); }
		public List<VoiceItemContext> voiceItem() {
			return getRuleContexts(VoiceItemContext.class);
		}
		public VoiceItemContext voiceItem(int i) {
			return getRuleContext(VoiceItemContext.class,i);
		}
		public LegatoScopeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_legatoScope; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterLegatoScope(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitLegatoScope(this);
		}
	}

	public final LegatoScopeContext legatoScope() throws RecognitionException {
		LegatoScopeContext _localctx = new LegatoScopeContext(_ctx, getState());
		enterRule(_localctx, 98, RULE_legatoScope);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(540);
			match(LEG_START);
			setState(544);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while ((((_la) & ~0x3f) == 0 && ((1L << _la) & 1342177296L) != 0) || ((((_la - 72)) & ~0x3f) == 0 && ((1L << (_la - 72)) & 8258501L) != 0)) {
				{
				{
				setState(541);
				voiceItem();
				}
				}
				setState(546);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(547);
			match(LEG_END);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TupletContext extends ParserRuleContext {
		public TerminalNode TUPLET_START() { return getToken(SIDScoreParser.TUPLET_START, 0); }
		public TerminalNode RBRACE() { return getToken(SIDScoreParser.RBRACE, 0); }
		public List<VoiceItemContext> voiceItem() {
			return getRuleContexts(VoiceItemContext.class);
		}
		public VoiceItemContext voiceItem(int i) {
			return getRuleContext(VoiceItemContext.class,i);
		}
		public TupletContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tuplet; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterTuplet(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitTuplet(this);
		}
	}

	public final TupletContext tuplet() throws RecognitionException {
		TupletContext _localctx = new TupletContext(_ctx, getState());
		enterRule(_localctx, 100, RULE_tuplet);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(549);
			match(TUPLET_START);
			setState(553);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while ((((_la) & ~0x3f) == 0 && ((1L << _la) & 1342177296L) != 0) || ((((_la - 72)) & ~0x3f) == 0 && ((1L << (_la - 72)) & 8258501L) != 0)) {
				{
				{
				setState(550);
				voiceItem();
				}
				}
				setState(555);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(556);
			match(RBRACE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RepeatContext extends ParserRuleContext {
		public TerminalNode LPAREN() { return getToken(SIDScoreParser.LPAREN, 0); }
		public TerminalNode REPEAT_END() { return getToken(SIDScoreParser.REPEAT_END, 0); }
		public List<VoiceItemContext> voiceItem() {
			return getRuleContexts(VoiceItemContext.class);
		}
		public VoiceItemContext voiceItem(int i) {
			return getRuleContext(VoiceItemContext.class,i);
		}
		public RepeatContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_repeat; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterRepeat(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitRepeat(this);
		}
	}

	public final RepeatContext repeat() throws RecognitionException {
		RepeatContext _localctx = new RepeatContext(_ctx, getState());
		enterRule(_localctx, 102, RULE_repeat);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(558);
			match(LPAREN);
			setState(562);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while ((((_la) & ~0x3f) == 0 && ((1L << _la) & 1342177296L) != 0) || ((((_la - 72)) & ~0x3f) == 0 && ((1L << (_la - 72)) & 8258501L) != 0)) {
				{
				{
				setState(559);
				voiceItem();
				}
				}
				setState(564);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(565);
			match(REPEAT_END);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class LoopStmtContext extends ParserRuleContext {
		public Token kind;
		public Token first;
		public Token last;
		public Token times;
		public Token count;
		public TerminalNode LOOP() { return getToken(SIDScoreParser.LOOP, 0); }
		public List<TerminalNode> ID() { return getTokens(SIDScoreParser.ID); }
		public TerminalNode ID(int i) {
			return getToken(SIDScoreParser.ID, i);
		}
		public List<TerminalNode> INT() { return getTokens(SIDScoreParser.INT); }
		public TerminalNode INT(int i) {
			return getToken(SIDScoreParser.INT, i);
		}
		public TerminalNode TO() { return getToken(SIDScoreParser.TO, 0); }
		public LoopStmtContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_loopStmt; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).enterLoopStmt(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof SIDScoreParserListener ) ((SIDScoreParserListener)listener).exitLoopStmt(this);
		}
	}

	public final LoopStmtContext loopStmt() throws RecognitionException {
		LoopStmtContext _localctx = new LoopStmtContext(_ctx, getState());
		enterRule(_localctx, 104, RULE_loopStmt);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(567);
			match(LOOP);
			setState(568);
			((LoopStmtContext)_localctx).kind = match(ID);
			setState(578);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==INT) {
				{
				setState(569);
				((LoopStmtContext)_localctx).first = match(INT);
				setState(572);
				_errHandler.sync(this);
				_la = _input.LA(1);
				if (_la==TO) {
					{
					setState(570);
					match(TO);
					setState(571);
					((LoopStmtContext)_localctx).last = match(INT);
					}
				}

				setState(576);
				_errHandler.sync(this);
				_la = _input.LA(1);
				if (_la==ID) {
					{
					setState(574);
					((LoopStmtContext)_localctx).times = match(ID);
					setState(575);
					((LoopStmtContext)_localctx).count = match(INT);
					}
				}

				}
			}

			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	public static final String _serializedATN =
		"\u0004\u0001c\u0245\u0002\u0000\u0007\u0000\u0002\u0001\u0007\u0001\u0002"+
		"\u0002\u0007\u0002\u0002\u0003\u0007\u0003\u0002\u0004\u0007\u0004\u0002"+
		"\u0005\u0007\u0005\u0002\u0006\u0007\u0006\u0002\u0007\u0007\u0007\u0002"+
		"\b\u0007\b\u0002\t\u0007\t\u0002\n\u0007\n\u0002\u000b\u0007\u000b\u0002"+
		"\f\u0007\f\u0002\r\u0007\r\u0002\u000e\u0007\u000e\u0002\u000f\u0007\u000f"+
		"\u0002\u0010\u0007\u0010\u0002\u0011\u0007\u0011\u0002\u0012\u0007\u0012"+
		"\u0002\u0013\u0007\u0013\u0002\u0014\u0007\u0014\u0002\u0015\u0007\u0015"+
		"\u0002\u0016\u0007\u0016\u0002\u0017\u0007\u0017\u0002\u0018\u0007\u0018"+
		"\u0002\u0019\u0007\u0019\u0002\u001a\u0007\u001a\u0002\u001b\u0007\u001b"+
		"\u0002\u001c\u0007\u001c\u0002\u001d\u0007\u001d\u0002\u001e\u0007\u001e"+
		"\u0002\u001f\u0007\u001f\u0002 \u0007 \u0002!\u0007!\u0002\"\u0007\"\u0002"+
		"#\u0007#\u0002$\u0007$\u0002%\u0007%\u0002&\u0007&\u0002\'\u0007\'\u0002"+
		"(\u0007(\u0002)\u0007)\u0002*\u0007*\u0002+\u0007+\u0002,\u0007,\u0002"+
		"-\u0007-\u0002.\u0007.\u0002/\u0007/\u00020\u00070\u00021\u00071\u0002"+
		"2\u00072\u00023\u00073\u00024\u00074\u0001\u0000\u0005\u0000l\b\u0000"+
		"\n\u0000\f\u0000o\t\u0000\u0001\u0000\u0001\u0000\u0001\u0001\u0001\u0001"+
		"\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001"+
		"\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001"+
		"\u0003\u0001\u0081\b\u0001\u0001\u0002\u0001\u0002\u0001\u0002\u0001\u0003"+
		"\u0001\u0003\u0001\u0003\u0001\u0004\u0001\u0004\u0001\u0004\u0001\u0005"+
		"\u0001\u0005\u0001\u0005\u0001\u0006\u0001\u0006\u0001\u0006\u0001\u0006"+
		"\u0001\u0006\u0001\u0007\u0001\u0007\u0001\u0007\u0001\b\u0001\b\u0001"+
		"\b\u0001\t\u0001\t\u0001\t\u0001\t\u0001\t\u0001\n\u0001\n\u0001\n\u0001"+
		"\n\u0005\n\u00a3\b\n\n\n\f\n\u00a6\t\n\u0001\n\u0001\n\u0001\u000b\u0001"+
		"\u000b\u0001\u000b\u0001\u000b\u0001\u000b\u0001\u000b\u0001\u000b\u0001"+
		"\u000b\u0001\u000b\u0001\u000b\u0003\u000b\u00b4\b\u000b\u0001\f\u0001"+
		"\f\u0001\f\u0001\f\u0005\f\u00ba\b\f\n\f\f\f\u00bd\t\f\u0001\f\u0001\f"+
		"\u0001\r\u0001\r\u0001\r\u0001\r\u0001\r\u0003\r\u00c6\b\r\u0001\u000e"+
		"\u0001\u000e\u0001\u000e\u0001\u000f\u0001\u000f\u0001\u0010\u0001\u0010"+
		"\u0001\u0010\u0001\u0010\u0001\u0011\u0001\u0011\u0001\u0011\u0001\u0012"+
		"\u0001\u0012\u0001\u0012\u0001\u0013\u0001\u0013\u0001\u0014\u0001\u0014"+
		"\u0003\u0014\u00db\b\u0014\u0001\u0014\u0001\u0014\u0003\u0014\u00df\b"+
		"\u0014\u0001\u0015\u0001\u0015\u0001\u0015\u0001\u0016\u0001\u0016\u0001"+
		"\u0016\u0001\u0016\u0005\u0016\u00e8\b\u0016\n\u0016\f\u0016\u00eb\t\u0016"+
		"\u0001\u0016\u0001\u0016\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017\u0001\u0017"+
		"\u0003\u0017\u012f\b\u0017\u0001\u0018\u0001\u0018\u0001\u0018\u0001\u0018"+
		"\u0001\u0018\u0001\u0018\u0001\u0018\u0003\u0018\u0138\b\u0018\u0001\u0019"+
		"\u0001\u0019\u0001\u001a\u0001\u001a\u0003\u001a\u013e\b\u001a\u0001\u001b"+
		"\u0001\u001b\u0001\u001c\u0001\u001c\u0001\u001d\u0001\u001d\u0001\u001d"+
		"\u0001\u001d\u0004\u001d\u0148\b\u001d\u000b\u001d\f\u001d\u0149\u0003"+
		"\u001d\u014c\b\u001d\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0003\u001e\u0199"+
		"\b\u001e\u0001\u001f\u0003\u001f\u019c\b\u001f\u0001\u001f\u0001\u001f"+
		"\u0001 \u0001 \u0001 \u0005 \u01a3\b \n \f \u01a6\t \u0001!\u0001!\u0001"+
		"\"\u0001\"\u0001#\u0001#\u0003#\u01ae\b#\u0001$\u0001$\u0001$\u0005$\u01b3"+
		"\b$\n$\f$\u01b6\t$\u0001%\u0001%\u0001&\u0001&\u0001&\u0001&\u0001&\u0005"+
		"&\u01bf\b&\n&\f&\u01c2\t&\u0001&\u0001&\u0001\'\u0001\'\u0001\'\u0001"+
		"\'\u0001\'\u0001\'\u0001\'\u0001\'\u0001\'\u0001\'\u0001\'\u0001\'\u0001"+
		"\'\u0001\'\u0001\'\u0003\'\u01d5\b\'\u0001(\u0001(\u0001(\u0001(\u0001"+
		"(\u0001(\u0003(\u01dd\b(\u0001)\u0001)\u0001*\u0004*\u01e2\b*\u000b*\f"+
		"*\u01e3\u0001+\u0001+\u0001+\u0001+\u0001+\u0001+\u0001+\u0001+\u0001"+
		"+\u0001+\u0001+\u0001+\u0001+\u0001+\u0001+\u0001+\u0003+\u01f6\b+\u0001"+
		",\u0001,\u0001,\u0003,\u01fb\b,\u0001-\u0001-\u0001-\u0001-\u0001-\u0005"+
		"-\u0202\b-\n-\f-\u0205\t-\u0001.\u0001.\u0001.\u0001.\u0001.\u0001.\u0001"+
		".\u0001.\u0001.\u0001.\u0001.\u0001.\u0003.\u0213\b.\u0001/\u0001/\u0003"+
		"/\u0217\b/\u0001/\u0001/\u00010\u00010\u00011\u00011\u00051\u021f\b1\n"+
		"1\f1\u0222\t1\u00011\u00011\u00012\u00012\u00052\u0228\b2\n2\f2\u022b"+
		"\t2\u00012\u00012\u00013\u00013\u00053\u0231\b3\n3\f3\u0234\t3\u00013"+
		"\u00013\u00014\u00014\u00014\u00014\u00014\u00034\u023d\b4\u00014\u0001"+
		"4\u00034\u0241\b4\u00034\u0243\b4\u00014\u0000\u00005\u0000\u0002\u0004"+
		"\u0006\b\n\f\u000e\u0010\u0012\u0014\u0016\u0018\u001a\u001c\u001e \""+
		"$&(*,.02468:<>@BDFHJLNPRTVXZ\\^`bdfh\u0000\u000e\u0002\u0000..__\u0001"+
		"\u000001\u0002\u0000\u000e\u000e__\u0001\u0000\u0012\u0014\u0001\u0000"+
		"\u0015\u0016\u0004\u0000##44@AFF\u0001\u0000\u0018\u001b\u0001\u0000_"+
		"`\u0001\u0000VW\u0001\u0000./\u0001\u0000)*\u0001\u0000+-\u0002\u0000"+
		"\f\f__\u0001\u0000[]\u0284\u0000m\u0001\u0000\u0000\u0000\u0002\u0080"+
		"\u0001\u0000\u0000\u0000\u0004\u0082\u0001\u0000\u0000\u0000\u0006\u0085"+
		"\u0001\u0000\u0000\u0000\b\u0088\u0001\u0000\u0000\u0000\n\u008b\u0001"+
		"\u0000\u0000\u0000\f\u008e\u0001\u0000\u0000\u0000\u000e\u0093\u0001\u0000"+
		"\u0000\u0000\u0010\u0096\u0001\u0000\u0000\u0000\u0012\u0099\u0001\u0000"+
		"\u0000\u0000\u0014\u009e\u0001\u0000\u0000\u0000\u0016\u00b3\u0001\u0000"+
		"\u0000\u0000\u0018\u00b5\u0001\u0000\u0000\u0000\u001a\u00c5\u0001\u0000"+
		"\u0000\u0000\u001c\u00c7\u0001\u0000\u0000\u0000\u001e\u00ca\u0001\u0000"+
		"\u0000\u0000 \u00cc\u0001\u0000\u0000\u0000\"\u00d0\u0001\u0000\u0000"+
		"\u0000$\u00d3\u0001\u0000\u0000\u0000&\u00d6\u0001\u0000\u0000\u0000("+
		"\u00de\u0001\u0000\u0000\u0000*\u00e0\u0001\u0000\u0000\u0000,\u00e3\u0001"+
		"\u0000\u0000\u0000.\u012e\u0001\u0000\u0000\u00000\u0130\u0001\u0000\u0000"+
		"\u00002\u0139\u0001\u0000\u0000\u00004\u013d\u0001\u0000\u0000\u00006"+
		"\u013f\u0001\u0000\u0000\u00008\u0141\u0001\u0000\u0000\u0000:\u0143\u0001"+
		"\u0000\u0000\u0000<\u0198\u0001\u0000\u0000\u0000>\u019b\u0001\u0000\u0000"+
		"\u0000@\u019f\u0001\u0000\u0000\u0000B\u01a7\u0001\u0000\u0000\u0000D"+
		"\u01a9\u0001\u0000\u0000\u0000F\u01ad\u0001\u0000\u0000\u0000H\u01af\u0001"+
		"\u0000\u0000\u0000J\u01b7\u0001\u0000\u0000\u0000L\u01b9\u0001\u0000\u0000"+
		"\u0000N\u01d4\u0001\u0000\u0000\u0000P\u01dc\u0001\u0000\u0000\u0000R"+
		"\u01de\u0001\u0000\u0000\u0000T\u01e1\u0001\u0000\u0000\u0000V\u01f5\u0001"+
		"\u0000\u0000\u0000X\u01fa\u0001\u0000\u0000\u0000Z\u01fc\u0001\u0000\u0000"+
		"\u0000\\\u0212\u0001\u0000\u0000\u0000^\u0216\u0001\u0000\u0000\u0000"+
		"`\u021a\u0001\u0000\u0000\u0000b\u021c\u0001\u0000\u0000\u0000d\u0225"+
		"\u0001\u0000\u0000\u0000f\u022e\u0001\u0000\u0000\u0000h\u0237\u0001\u0000"+
		"\u0000\u0000jl\u0003\u0002\u0001\u0000kj\u0001\u0000\u0000\u0000lo\u0001"+
		"\u0000\u0000\u0000mk\u0001\u0000\u0000\u0000mn\u0001\u0000\u0000\u0000"+
		"np\u0001\u0000\u0000\u0000om\u0001\u0000\u0000\u0000pq\u0005\u0000\u0000"+
		"\u0001q\u0001\u0001\u0000\u0000\u0000r\u0081\u0003\u0004\u0002\u0000s"+
		"\u0081\u0003\u0006\u0003\u0000t\u0081\u0003\b\u0004\u0000u\u0081\u0003"+
		"\n\u0005\u0000v\u0081\u0003\f\u0006\u0000w\u0081\u0003h4\u0000x\u0081"+
		"\u0003\u0010\b\u0000y\u0081\u0003\u0012\t\u0000z\u0081\u0003\u0014\n\u0000"+
		"{\u0081\u0003L&\u0000|\u0081\u0003\u0018\f\u0000}\u0081\u0003:\u001d\u0000"+
		"~\u0081\u0003\u000e\u0007\u0000\u007f\u0081\u0003Z-\u0000\u0080r\u0001"+
		"\u0000\u0000\u0000\u0080s\u0001\u0000\u0000\u0000\u0080t\u0001\u0000\u0000"+
		"\u0000\u0080u\u0001\u0000\u0000\u0000\u0080v\u0001\u0000\u0000\u0000\u0080"+
		"w\u0001\u0000\u0000\u0000\u0080x\u0001\u0000\u0000\u0000\u0080y\u0001"+
		"\u0000\u0000\u0000\u0080z\u0001\u0000\u0000\u0000\u0080{\u0001\u0000\u0000"+
		"\u0000\u0080|\u0001\u0000\u0000\u0000\u0080}\u0001\u0000\u0000\u0000\u0080"+
		"~\u0001\u0000\u0000\u0000\u0080\u007f\u0001\u0000\u0000\u0000\u0081\u0003"+
		"\u0001\u0000\u0000\u0000\u0082\u0083\u0005\u0001\u0000\u0000\u0083\u0084"+
		"\u0005a\u0000\u0000\u0084\u0005\u0001\u0000\u0000\u0000\u0085\u0086\u0005"+
		"\u0002\u0000\u0000\u0086\u0087\u0005a\u0000\u0000\u0087\u0007\u0001\u0000"+
		"\u0000\u0000\u0088\u0089\u0005\u0003\u0000\u0000\u0089\u008a\u0005a\u0000"+
		"\u0000\u008a\t\u0001\u0000\u0000\u0000\u008b\u008c\u0005\u0004\u0000\u0000"+
		"\u008c\u008d\u0005_\u0000\u0000\u008d\u000b\u0001\u0000\u0000\u0000\u008e"+
		"\u008f\u0005\u0005\u0000\u0000\u008f\u0090\u0005_\u0000\u0000\u0090\u0091"+
		"\u0005U\u0000\u0000\u0091\u0092\u0005_\u0000\u0000\u0092\r\u0001\u0000"+
		"\u0000\u0000\u0093\u0094\u0005\u001e\u0000\u0000\u0094\u0095\u0007\u0000"+
		"\u0000\u0000\u0095\u000f\u0001\u0000\u0000\u0000\u0096\u0097\u0005\u0006"+
		"\u0000\u0000\u0097\u0098\u0007\u0001\u0000\u0000\u0098\u0011\u0001\u0000"+
		"\u0000\u0000\u0099\u009a\u0005\b\u0000\u0000\u009a\u009b\u0005a\u0000"+
		"\u0000\u009b\u009c\u0005\t\u0000\u0000\u009c\u009d\u0005_\u0000\u0000"+
		"\u009d\u0013\u0001\u0000\u0000\u0000\u009e\u009f\u0005\u0007\u0000\u0000"+
		"\u009f\u00a0\u0005_\u0000\u0000\u00a0\u00a4\u0005L\u0000\u0000\u00a1\u00a3"+
		"\u0003\u0016\u000b\u0000\u00a2\u00a1\u0001\u0000\u0000\u0000\u00a3\u00a6"+
		"\u0001\u0000\u0000\u0000\u00a4\u00a2\u0001\u0000\u0000\u0000\u00a4\u00a5"+
		"\u0001\u0000\u0000\u0000\u00a5\u00a7\u0001\u0000\u0000\u0000\u00a6\u00a4"+
		"\u0001\u0000\u0000\u0000\u00a7\u00a8\u0005K\u0000\u0000\u00a8\u0015\u0001"+
		"\u0000\u0000\u0000\u00a9\u00b4\u0003\u0004\u0002\u0000\u00aa\u00b4\u0003"+
		"\u0006\u0003\u0000\u00ab\u00b4\u0003\b\u0004\u0000\u00ac\u00b4\u0003\n"+
		"\u0005\u0000\u00ad\u00b4\u0003\f\u0006\u0000\u00ae\u00b4\u0003h4\u0000"+
		"\u00af\u00b4\u0003\u0010\b\u0000\u00b0\u00b4\u0003\u000e\u0007\u0000\u00b1"+
		"\u00b4\u0003\u0018\f\u0000\u00b2\u00b4\u0003Z-\u0000\u00b3\u00a9\u0001"+
		"\u0000\u0000\u0000\u00b3\u00aa\u0001\u0000\u0000\u0000\u00b3\u00ab\u0001"+
		"\u0000\u0000\u0000\u00b3\u00ac\u0001\u0000\u0000\u0000\u00b3\u00ad\u0001"+
		"\u0000\u0000\u0000\u00b3\u00ae\u0001\u0000\u0000\u0000\u00b3\u00af\u0001"+
		"\u0000\u0000\u0000\u00b3\u00b0\u0001\u0000\u0000\u0000\u00b3\u00b1\u0001"+
		"\u0000\u0000\u0000\u00b3\u00b2\u0001\u0000\u0000\u0000\u00b4\u0017\u0001"+
		"\u0000\u0000\u0000\u00b5\u00b6\u0005\r\u0000\u0000\u00b6\u00b7\u0005^"+
		"\u0000\u0000\u00b7\u00bb\u0005L\u0000\u0000\u00b8\u00ba\u0003\u001a\r"+
		"\u0000\u00b9\u00b8\u0001\u0000\u0000\u0000\u00ba\u00bd\u0001\u0000\u0000"+
		"\u0000\u00bb\u00b9\u0001\u0000\u0000\u0000\u00bb\u00bc\u0001\u0000\u0000"+
		"\u0000\u00bc\u00be\u0001\u0000\u0000\u0000\u00bd\u00bb\u0001\u0000\u0000"+
		"\u0000\u00be\u00bf\u0005K\u0000\u0000\u00bf\u0019\u0001\u0000\u0000\u0000"+
		"\u00c0\u00c6\u0003\u001c\u000e\u0000\u00c1\u00c6\u0003 \u0010\u0000\u00c2"+
		"\u00c6\u0003\"\u0011\u0000\u00c3\u00c6\u0003$\u0012\u0000\u00c4\u00c6"+
		"\u0003(\u0014\u0000\u00c5\u00c0\u0001\u0000\u0000\u0000\u00c5\u00c1\u0001"+
		"\u0000\u0000\u0000\u00c5\u00c2\u0001\u0000\u0000\u0000\u00c5\u00c3\u0001"+
		"\u0000\u0000\u0000\u00c5\u00c4\u0001\u0000\u0000\u0000\u00c6\u001b\u0001"+
		"\u0000\u0000\u0000\u00c7\u00c8\u0005\u001d\u0000\u0000\u00c8\u00c9\u0003"+
		"\u001e\u000f\u0000\u00c9\u001d\u0001\u0000\u0000\u0000\u00ca\u00cb\u0007"+
		"\u0002\u0000\u0000\u00cb\u001f\u0001\u0000\u0000\u0000\u00cc\u00cd\u0005"+
		"\u000f\u0000\u0000\u00cd\u00ce\u0005_\u0000\u0000\u00ce\u00cf\u0005\u0010"+
		"\u0000\u0000\u00cf!\u0001\u0000\u0000\u0000\u00d0\u00d1\u0005\u0011\u0000"+
		"\u0000\u00d1\u00d2\u0005_\u0000\u0000\u00d2#\u0001\u0000\u0000\u0000\u00d3"+
		"\u00d4\u0005)\u0000\u0000\u00d4\u00d5\u0003&\u0013\u0000\u00d5%\u0001"+
		"\u0000\u0000\u0000\u00d6\u00d7\u0007\u0003\u0000\u0000\u00d7\'\u0001\u0000"+
		"\u0000\u0000\u00d8\u00da\u0003.\u0017\u0000\u00d9\u00db\u0003*\u0015\u0000"+
		"\u00da\u00d9\u0001\u0000\u0000\u0000\u00da\u00db\u0001\u0000\u0000\u0000"+
		"\u00db\u00df\u0001\u0000\u0000\u0000\u00dc\u00df\u00030\u0018\u0000\u00dd"+
		"\u00df\u0003,\u0016\u0000\u00de\u00d8\u0001\u0000\u0000\u0000\u00de\u00dc"+
		"\u0001\u0000\u0000\u0000\u00de\u00dd\u0001\u0000\u0000\u0000\u00df)\u0001"+
		"\u0000\u0000\u0000\u00e0\u00e1\u0005M\u0000\u0000\u00e1\u00e2\u0005_\u0000"+
		"\u0000\u00e2+\u0001\u0000\u0000\u0000\u00e3\u00e4\u0007\u0004\u0000\u0000"+
		"\u00e4\u00e5\u0005_\u0000\u0000\u00e5\u00e9\u0005L\u0000\u0000\u00e6\u00e8"+
		"\u0003.\u0017\u0000\u00e7\u00e6\u0001\u0000\u0000\u0000\u00e8\u00eb\u0001"+
		"\u0000\u0000\u0000\u00e9\u00e7\u0001\u0000\u0000\u0000\u00e9\u00ea\u0001"+
		"\u0000\u0000\u0000\u00ea\u00ec\u0001\u0000\u0000\u0000\u00eb\u00e9\u0001"+
		"\u0000\u0000\u0000\u00ec\u00ed\u0005K\u0000\u0000\u00ed-\u0001\u0000\u0000"+
		"\u0000\u00ee\u00ef\u00052\u0000\u0000\u00ef\u00f0\u0005S\u0000\u0000\u00f0"+
		"\u012f\u0003@ \u0000\u00f1\u00f2\u0005\'\u0000\u0000\u00f2\u00f3\u0005"+
		"S\u0000\u0000\u00f3\u012f\u0003B!\u0000\u00f4\u00f5\u0005\u001f\u0000"+
		"\u0000\u00f5\u00f6\u0005S\u0000\u0000\u00f6\u012f\u0003B!\u0000\u00f7"+
		"\u00f8\u0005 \u0000\u0000\u00f8\u00f9\u0005S\u0000\u0000\u00f9\u012f\u0003"+
		"B!\u0000\u00fa\u012f\u0005&\u0000\u0000\u00fb\u00fc\u0005@\u0000\u0000"+
		"\u00fc\u00fd\u0005S\u0000\u0000\u00fd\u012f\u0005[\u0000\u0000\u00fe\u00ff"+
		"\u0005A\u0000\u0000\u00ff\u0100\u0005S\u0000\u0000\u0100\u012f\u00038"+
		"\u001c\u0000\u0101\u0102\u00054\u0000\u0000\u0102\u0103\u0005S\u0000\u0000"+
		"\u0103\u012f\u00038\u001c\u0000\u0104\u0105\u00055\u0000\u0000\u0105\u0106"+
		"\u0005S\u0000\u0000\u0106\u012f\u00038\u001c\u0000\u0107\u0108\u00056"+
		"\u0000\u0000\u0108\u0109\u0005S\u0000\u0000\u0109\u012f\u00038\u001c\u0000"+
		"\u010a\u010b\u00053\u0000\u0000\u010b\u010c\u0005S\u0000\u0000\u010c\u010d"+
		"\u0005_\u0000\u0000\u010d\u010e\u0005T\u0000\u0000\u010e\u010f\u0005_"+
		"\u0000\u0000\u010f\u0110\u0005T\u0000\u0000\u0110\u0111\u0005_\u0000\u0000"+
		"\u0111\u0112\u0005T\u0000\u0000\u0112\u012f\u0005_\u0000\u0000\u0113\u0114"+
		"\u0005B\u0000\u0000\u0114\u0115\u0005S\u0000\u0000\u0115\u012f\u0005_"+
		"\u0000\u0000\u0116\u0117\u0005C\u0000\u0000\u0117\u0118\u0005S\u0000\u0000"+
		"\u0118\u012f\u0005_\u0000\u0000\u0119\u011a\u0005D\u0000\u0000\u011a\u011b"+
		"\u0005S\u0000\u0000\u011b\u012f\u0005_\u0000\u0000\u011c\u011d\u0005E"+
		"\u0000\u0000\u011d\u011e\u0005S\u0000\u0000\u011e\u012f\u0005_\u0000\u0000"+
		"\u011f\u0120\u0005!\u0000\u0000\u0120\u0121\u0005S\u0000\u0000\u0121\u012f"+
		"\u0003F#\u0000\u0122\u0123\u0005\"\u0000\u0000\u0123\u0124\u0005S\u0000"+
		"\u0000\u0124\u012f\u00038\u001c\u0000\u0125\u0126\u0005#\u0000\u0000\u0126"+
		"\u0127\u0005S\u0000\u0000\u0127\u012f\u00038\u001c\u0000\u0128\u0129\u0005"+
		"$\u0000\u0000\u0129\u012a\u0005S\u0000\u0000\u012a\u012f\u0005_\u0000"+
		"\u0000\u012b\u012c\u0005F\u0000\u0000\u012c\u012d\u0005S\u0000\u0000\u012d"+
		"\u012f\u0005_\u0000\u0000\u012e\u00ee\u0001\u0000\u0000\u0000\u012e\u00f1"+
		"\u0001\u0000\u0000\u0000\u012e\u00f4\u0001\u0000\u0000\u0000\u012e\u00f7"+
		"\u0001\u0000\u0000\u0000\u012e\u00fa\u0001\u0000\u0000\u0000\u012e\u00fb"+
		"\u0001\u0000\u0000\u0000\u012e\u00fe\u0001\u0000\u0000\u0000\u012e\u0101"+
		"\u0001\u0000\u0000\u0000\u012e\u0104\u0001\u0000\u0000\u0000\u012e\u0107"+
		"\u0001\u0000\u0000\u0000\u012e\u010a\u0001\u0000\u0000\u0000\u012e\u0113"+
		"\u0001\u0000\u0000\u0000\u012e\u0116\u0001\u0000\u0000\u0000\u012e\u0119"+
		"\u0001\u0000\u0000\u0000\u012e\u011c\u0001\u0000\u0000\u0000\u012e\u011f"+
		"\u0001\u0000\u0000\u0000\u012e\u0122\u0001\u0000\u0000\u0000\u012e\u0125"+
		"\u0001\u0000\u0000\u0000\u012e\u0128\u0001\u0000\u0000\u0000\u012e\u012b"+
		"\u0001\u0000\u0000\u0000\u012f/\u0001\u0000\u0000\u0000\u0130\u0131\u0003"+
		"2\u0019\u0000\u0131\u0132\u00034\u001a\u0000\u0132\u0133\u0005\u0017\u0000"+
		"\u0000\u0133\u0134\u00034\u001a\u0000\u0134\u0135\u0005M\u0000\u0000\u0135"+
		"\u0137\u0005_\u0000\u0000\u0136\u0138\u00036\u001b\u0000\u0137\u0136\u0001"+
		"\u0000\u0000\u0000\u0137\u0138\u0001\u0000\u0000\u0000\u01381\u0001\u0000"+
		"\u0000\u0000\u0139\u013a\u0007\u0005\u0000\u0000\u013a3\u0001\u0000\u0000"+
		"\u0000\u013b\u013e\u0005[\u0000\u0000\u013c\u013e\u00038\u001c\u0000\u013d"+
		"\u013b\u0001\u0000\u0000\u0000\u013d\u013c\u0001\u0000\u0000\u0000\u013e"+
		"5\u0001\u0000\u0000\u0000\u013f\u0140\u0007\u0006\u0000\u0000\u01407\u0001"+
		"\u0000\u0000\u0000\u0141\u0142\u0007\u0007\u0000\u0000\u01429\u0001\u0000"+
		"\u0000\u0000\u0143\u0144\u0005\u001c\u0000\u0000\u0144\u014b\u0005^\u0000"+
		"\u0000\u0145\u014c\u0005a\u0000\u0000\u0146\u0148\u0003<\u001e\u0000\u0147"+
		"\u0146\u0001\u0000\u0000\u0000\u0148\u0149\u0001\u0000\u0000\u0000\u0149"+
		"\u0147\u0001\u0000\u0000\u0000\u0149\u014a\u0001\u0000\u0000\u0000\u014a"+
		"\u014c\u0001\u0000\u0000\u0000\u014b\u0145\u0001\u0000\u0000\u0000\u014b"+
		"\u0147\u0001\u0000\u0000\u0000\u014c;\u0001\u0000\u0000\u0000\u014d\u014e"+
		"\u00052\u0000\u0000\u014e\u014f\u0005S\u0000\u0000\u014f\u0199\u0003@"+
		" \u0000\u0150\u0151\u00053\u0000\u0000\u0151\u0152\u0005S\u0000\u0000"+
		"\u0152\u0153\u0005_\u0000\u0000\u0153\u0154\u0005T\u0000\u0000\u0154\u0155"+
		"\u0005_\u0000\u0000\u0155\u0156\u0005T\u0000\u0000\u0156\u0157\u0005_"+
		"\u0000\u0000\u0157\u0158\u0005T\u0000\u0000\u0158\u0199\u0005_\u0000\u0000"+
		"\u0159\u015a\u00054\u0000\u0000\u015a\u015b\u0005S\u0000\u0000\u015b\u0199"+
		"\u0007\u0007\u0000\u0000\u015c\u015d\u00055\u0000\u0000\u015d\u015e\u0005"+
		"S\u0000\u0000\u015e\u0199\u0007\u0007\u0000\u0000\u015f\u0160\u00056\u0000"+
		"\u0000\u0160\u0161\u0005S\u0000\u0000\u0161\u0199\u0007\u0007\u0000\u0000"+
		"\u0162\u0163\u0005!\u0000\u0000\u0163\u0164\u0005S\u0000\u0000\u0164\u0199"+
		"\u0003F#\u0000\u0165\u0166\u0005#\u0000\u0000\u0166\u0167\u0005S\u0000"+
		"\u0000\u0167\u0199\u0007\u0007\u0000\u0000\u0168\u0169\u0005$\u0000\u0000"+
		"\u0169\u016a\u0005S\u0000\u0000\u016a\u0199\u0005_\u0000\u0000\u016b\u016c"+
		"\u0005\'\u0000\u0000\u016c\u016d\u0005S\u0000\u0000\u016d\u0199\u0003"+
		"D\"\u0000\u016e\u016f\u0005(\u0000\u0000\u016f\u0170\u0005S\u0000\u0000"+
		"\u0170\u0199\u0005_\u0000\u0000\u0171\u0172\u00057\u0000\u0000\u0172\u0173"+
		"\u0005S\u0000\u0000\u0173\u0199\u0005^\u0000\u0000\u0174\u0175\u00058"+
		"\u0000\u0000\u0175\u0176\u0005S\u0000\u0000\u0176\u0199\u0007\u0007\u0000"+
		"\u0000\u0177\u0178\u00059\u0000\u0000\u0178\u0179\u0005S\u0000\u0000\u0179"+
		"\u0199\u0007\u0007\u0000\u0000\u017a\u017b\u0005:\u0000\u0000\u017b\u017c"+
		"\u0005S\u0000\u0000\u017c\u0199\u0003>\u001f\u0000\u017d\u017e\u0005;"+
		"\u0000\u0000\u017e\u017f\u0005S\u0000\u0000\u017f\u0199\u0005^\u0000\u0000"+
		"\u0180\u0181\u0005<\u0000\u0000\u0181\u0182\u0005S\u0000\u0000\u0182\u0199"+
		"\u0005^\u0000\u0000\u0183\u0184\u0005=\u0000\u0000\u0184\u0185\u0005S"+
		"\u0000\u0000\u0185\u0199\u0005^\u0000\u0000\u0186\u0187\u0005>\u0000\u0000"+
		"\u0187\u0188\u0005S\u0000\u0000\u0188\u0199\u0005^\u0000\u0000\u0189\u018a"+
		"\u0005?\u0000\u0000\u018a\u018b\u0005S\u0000\u0000\u018b\u018c\u0005_"+
		"\u0000\u0000\u018c\u018d\u0005T\u0000\u0000\u018d\u018e\u0005_\u0000\u0000"+
		"\u018e\u018f\u0005T\u0000\u0000\u018f\u0190\u0005_\u0000\u0000\u0190\u0191"+
		"\u0005T\u0000\u0000\u0191\u0199\u0005_\u0000\u0000\u0192\u0193\u0005\u001f"+
		"\u0000\u0000\u0193\u0194\u0005S\u0000\u0000\u0194\u0199\u0003B!\u0000"+
		"\u0195\u0196\u0005 \u0000\u0000\u0196\u0197\u0005S\u0000\u0000\u0197\u0199"+
		"\u0003B!\u0000\u0198\u014d\u0001\u0000\u0000\u0000\u0198\u0150\u0001\u0000"+
		"\u0000\u0000\u0198\u0159\u0001\u0000\u0000\u0000\u0198\u015c\u0001\u0000"+
		"\u0000\u0000\u0198\u015f\u0001\u0000\u0000\u0000\u0198\u0162\u0001\u0000"+
		"\u0000\u0000\u0198\u0165\u0001\u0000\u0000\u0000\u0198\u0168\u0001\u0000"+
		"\u0000\u0000\u0198\u016b\u0001\u0000\u0000\u0000\u0198\u016e\u0001\u0000"+
		"\u0000\u0000\u0198\u0171\u0001\u0000\u0000\u0000\u0198\u0174\u0001\u0000"+
		"\u0000\u0000\u0198\u0177\u0001\u0000\u0000\u0000\u0198\u017a\u0001\u0000"+
		"\u0000\u0000\u0198\u017d\u0001\u0000\u0000\u0000\u0198\u0180\u0001\u0000"+
		"\u0000\u0000\u0198\u0183\u0001\u0000\u0000\u0000\u0198\u0186\u0001\u0000"+
		"\u0000\u0000\u0198\u0189\u0001\u0000\u0000\u0000\u0198\u0192\u0001\u0000"+
		"\u0000\u0000\u0198\u0195\u0001\u0000\u0000\u0000\u0199=\u0001\u0000\u0000"+
		"\u0000\u019a\u019c\u0007\b\u0000\u0000\u019b\u019a\u0001\u0000\u0000\u0000"+
		"\u019b\u019c\u0001\u0000\u0000\u0000\u019c\u019d\u0001\u0000\u0000\u0000"+
		"\u019d\u019e\u0005_\u0000\u0000\u019e?\u0001\u0000\u0000\u0000\u019f\u01a4"+
		"\u0005G\u0000\u0000\u01a0\u01a1\u0005V\u0000\u0000\u01a1\u01a3\u0005G"+
		"\u0000\u0000\u01a2\u01a0\u0001\u0000\u0000\u0000\u01a3\u01a6\u0001\u0000"+
		"\u0000\u0000\u01a4\u01a2\u0001\u0000\u0000\u0000\u01a4\u01a5\u0001\u0000"+
		"\u0000\u0000\u01a5A\u0001\u0000\u0000\u0000\u01a6\u01a4\u0001\u0000\u0000"+
		"\u0000\u01a7\u01a8\u0007\t\u0000\u0000\u01a8C\u0001\u0000\u0000\u0000"+
		"\u01a9\u01aa\u0007\n\u0000\u0000\u01aaE\u0001\u0000\u0000\u0000\u01ab"+
		"\u01ae\u0005.\u0000\u0000\u01ac\u01ae\u0003H$\u0000\u01ad\u01ab\u0001"+
		"\u0000\u0000\u0000\u01ad\u01ac\u0001\u0000\u0000\u0000\u01aeG\u0001\u0000"+
		"\u0000\u0000\u01af\u01b4\u0003J%\u0000\u01b0\u01b1\u0005V\u0000\u0000"+
		"\u01b1\u01b3\u0003J%\u0000\u01b2\u01b0\u0001\u0000\u0000\u0000\u01b3\u01b6"+
		"\u0001\u0000\u0000\u0000\u01b4\u01b2\u0001\u0000\u0000\u0000\u01b4\u01b5"+
		"\u0001\u0000\u0000\u0000\u01b5I\u0001\u0000\u0000\u0000\u01b6\u01b4\u0001"+
		"\u0000\u0000\u0000\u01b7\u01b8\u0007\u000b\u0000\u0000\u01b8K\u0001\u0000"+
		"\u0000\u0000\u01b9\u01ba\u0005\n\u0000\u0000\u01ba\u01bb\u0005^\u0000"+
		"\u0000\u01bb\u01bc\u0005^\u0000\u0000\u01bc\u01c0\u0005L\u0000\u0000\u01bd"+
		"\u01bf\u0003N\'\u0000\u01be\u01bd\u0001\u0000\u0000\u0000\u01bf\u01c2"+
		"\u0001\u0000\u0000\u0000\u01c0\u01be\u0001\u0000\u0000\u0000\u01c0\u01c1"+
		"\u0001\u0000\u0000\u0000\u01c1\u01c3\u0001\u0000\u0000\u0000\u01c2\u01c0"+
		"\u0001\u0000\u0000\u0000\u01c3\u01c4\u0005K\u0000\u0000\u01c4M\u0001\u0000"+
		"\u0000\u0000\u01c5\u01c6\u0003P(\u0000\u01c6\u01c7\u0005M\u0000\u0000"+
		"\u01c7\u01c8\u0003R)\u0000\u01c8\u01d5\u0001\u0000\u0000\u0000\u01c9\u01ca"+
		"\u0003P(\u0000\u01ca\u01cb\u0005\f\u0000\u0000\u01cb\u01d5\u0001\u0000"+
		"\u0000\u0000\u01cc\u01cd\u0003T*\u0000\u01cd\u01ce\u0005M\u0000\u0000"+
		"\u01ce\u01cf\u0003R)\u0000\u01cf\u01d5\u0001\u0000\u0000\u0000\u01d0\u01d1"+
		"\u0003T*\u0000\u01d1\u01d2\u0005\f\u0000\u0000\u01d2\u01d5\u0001\u0000"+
		"\u0000\u0000\u01d3\u01d5\u0005\u000b\u0000\u0000\u01d4\u01c5\u0001\u0000"+
		"\u0000\u0000\u01d4\u01c9\u0001\u0000\u0000\u0000\u01d4\u01cc\u0001\u0000"+
		"\u0000\u0000\u01d4\u01d0\u0001\u0000\u0000\u0000\u01d4\u01d3\u0001\u0000"+
		"\u0000\u0000\u01d5O\u0001\u0000\u0000\u0000\u01d6\u01dd\u0003@ \u0000"+
		"\u01d7\u01dd\u0005/\u0000\u0000\u01d8\u01dd\u0005.\u0000\u0000\u01d9\u01dd"+
		"\u0005`\u0000\u0000\u01da\u01dd\u0003>\u001f\u0000\u01db\u01dd\u0005_"+
		"\u0000\u0000\u01dc\u01d6\u0001\u0000\u0000\u0000\u01dc\u01d7\u0001\u0000"+
		"\u0000\u0000\u01dc\u01d8\u0001\u0000\u0000\u0000\u01dc\u01d9\u0001\u0000"+
		"\u0000\u0000\u01dc\u01da\u0001\u0000\u0000\u0000\u01dc\u01db\u0001\u0000"+
		"\u0000\u0000\u01ddQ\u0001\u0000\u0000\u0000\u01de\u01df\u0007\f\u0000"+
		"\u0000\u01dfS\u0001\u0000\u0000\u0000\u01e0\u01e2\u0003V+\u0000\u01e1"+
		"\u01e0\u0001\u0000\u0000\u0000\u01e2\u01e3\u0001\u0000\u0000\u0000\u01e3"+
		"\u01e1\u0001\u0000\u0000\u0000\u01e3\u01e4\u0001\u0000\u0000\u0000\u01e4"+
		"U\u0001\u0000\u0000\u0000\u01e5\u01e6\u00052\u0000\u0000\u01e6\u01e7\u0005"+
		"S\u0000\u0000\u01e7\u01f6\u0003@ \u0000\u01e8\u01e9\u0005%\u0000\u0000"+
		"\u01e9\u01ea\u0005S\u0000\u0000\u01ea\u01f6\u0003X,\u0000\u01eb\u01ec"+
		"\u0005\'\u0000\u0000\u01ec\u01ed\u0005S\u0000\u0000\u01ed\u01f6\u0003"+
		"B!\u0000\u01ee\u01ef\u0005 \u0000\u0000\u01ef\u01f0\u0005S\u0000\u0000"+
		"\u01f0\u01f6\u0003B!\u0000\u01f1\u01f2\u0005\u001f\u0000\u0000\u01f2\u01f3"+
		"\u0005S\u0000\u0000\u01f3\u01f6\u0003B!\u0000\u01f4\u01f6\u0005&\u0000"+
		"\u0000\u01f5\u01e5\u0001\u0000\u0000\u0000\u01f5\u01e8\u0001\u0000\u0000"+
		"\u0000\u01f5\u01eb\u0001\u0000\u0000\u0000\u01f5\u01ee\u0001\u0000\u0000"+
		"\u0000\u01f5\u01f1\u0001\u0000\u0000\u0000\u01f5\u01f4\u0001\u0000\u0000"+
		"\u0000\u01f6W\u0001\u0000\u0000\u0000\u01f7\u01fb\u0005[\u0000\u0000\u01f8"+
		"\u01fb\u0003>\u001f\u0000\u01f9\u01fb\u0005.\u0000\u0000\u01fa\u01f7\u0001"+
		"\u0000\u0000\u0000\u01fa\u01f8\u0001\u0000\u0000\u0000\u01fa\u01f9\u0001"+
		"\u0000\u0000\u0000\u01fbY\u0001\u0000\u0000\u0000\u01fc\u01fd\u0005\u001d"+
		"\u0000\u0000\u01fd\u01fe\u0005_\u0000\u0000\u01fe\u01ff\u0005^\u0000\u0000"+
		"\u01ff\u0203\u0005R\u0000\u0000\u0200\u0202\u0003\\.\u0000\u0201\u0200"+
		"\u0001\u0000\u0000\u0000\u0202\u0205\u0001\u0000\u0000\u0000\u0203\u0201"+
		"\u0001\u0000\u0000\u0000\u0203\u0204\u0001\u0000\u0000\u0000\u0204[\u0001"+
		"\u0000\u0000\u0000\u0205\u0203\u0001\u0000\u0000\u0000\u0206\u0213\u0005"+
		"Y\u0000\u0000\u0207\u0213\u0005Z\u0000\u0000\u0208\u0213\u0005P\u0000"+
		"\u0000\u0209\u0213\u0005Q\u0000\u0000\u020a\u0213\u0003\u000e\u0007\u0000"+
		"\u020b\u0213\u0003\n\u0005\u0000\u020c\u0213\u0003^/\u0000\u020d\u0213"+
		"\u0003`0\u0000\u020e\u0213\u0005O\u0000\u0000\u020f\u0213\u0003b1\u0000"+
		"\u0210\u0213\u0003d2\u0000\u0211\u0213\u0003f3\u0000\u0212\u0206\u0001"+
		"\u0000\u0000\u0000\u0212\u0207\u0001\u0000\u0000\u0000\u0212\u0208\u0001"+
		"\u0000\u0000\u0000\u0212\u0209\u0001\u0000\u0000\u0000\u0212\u020a\u0001"+
		"\u0000\u0000\u0000\u0212\u020b\u0001\u0000\u0000\u0000\u0212\u020c\u0001"+
		"\u0000\u0000\u0000\u0212\u020d\u0001\u0000\u0000\u0000\u0212\u020e\u0001"+
		"\u0000\u0000\u0000\u0212\u020f\u0001\u0000\u0000\u0000\u0212\u0210\u0001"+
		"\u0000\u0000\u0000\u0212\u0211\u0001\u0000\u0000\u0000\u0213]\u0001\u0000"+
		"\u0000\u0000\u0214\u0215\u0005\u001c\u0000\u0000\u0215\u0217\u0005S\u0000"+
		"\u0000\u0216\u0214\u0001\u0000\u0000\u0000\u0216\u0217\u0001\u0000\u0000"+
		"\u0000\u0217\u0218\u0001\u0000\u0000\u0000\u0218\u0219\u0005^\u0000\u0000"+
		"\u0219_\u0001\u0000\u0000\u0000\u021a\u021b\u0007\r\u0000\u0000\u021b"+
		"a\u0001\u0000\u0000\u0000\u021c\u0220\u0005H\u0000\u0000\u021d\u021f\u0003"+
		"\\.\u0000\u021e\u021d\u0001\u0000\u0000\u0000\u021f\u0222\u0001\u0000"+
		"\u0000\u0000\u0220\u021e\u0001\u0000\u0000\u0000\u0220\u0221\u0001\u0000"+
		"\u0000\u0000\u0221\u0223\u0001\u0000\u0000\u0000\u0222\u0220\u0001\u0000"+
		"\u0000\u0000\u0223\u0224\u0005I\u0000\u0000\u0224c\u0001\u0000\u0000\u0000"+
		"\u0225\u0229\u0005J\u0000\u0000\u0226\u0228\u0003\\.\u0000\u0227\u0226"+
		"\u0001\u0000\u0000\u0000\u0228\u022b\u0001\u0000\u0000\u0000\u0229\u0227"+
		"\u0001\u0000\u0000\u0000\u0229\u022a\u0001\u0000\u0000\u0000\u022a\u022c"+
		"\u0001\u0000\u0000\u0000\u022b\u0229\u0001\u0000\u0000\u0000\u022c\u022d"+
		"\u0005K\u0000\u0000\u022de\u0001\u0000\u0000\u0000\u022e\u0232\u0005N"+
		"\u0000\u0000\u022f\u0231\u0003\\.\u0000\u0230\u022f\u0001\u0000\u0000"+
		"\u0000\u0231\u0234\u0001\u0000\u0000\u0000\u0232\u0230\u0001\u0000\u0000"+
		"\u0000\u0232\u0233\u0001\u0000\u0000\u0000\u0233\u0235\u0001\u0000\u0000"+
		"\u0000\u0234\u0232\u0001\u0000\u0000\u0000\u0235\u0236\u0005X\u0000\u0000"+
		"\u0236g\u0001\u0000\u0000\u0000\u0237\u0238\u0005\u000b\u0000\u0000\u0238"+
		"\u0242\u0005^\u0000\u0000\u0239\u023c\u0005_\u0000\u0000\u023a\u023b\u0005"+
		"\u0017\u0000\u0000\u023b\u023d\u0005_\u0000\u0000\u023c\u023a\u0001\u0000"+
		"\u0000\u0000\u023c\u023d\u0001\u0000\u0000\u0000\u023d\u0240\u0001\u0000"+
		"\u0000\u0000\u023e\u023f\u0005^\u0000\u0000\u023f\u0241\u0005_\u0000\u0000"+
		"\u0240\u023e\u0001\u0000\u0000\u0000\u0240\u0241\u0001\u0000\u0000\u0000"+
		"\u0241\u0243\u0001\u0000\u0000\u0000\u0242\u0239\u0001\u0000\u0000\u0000"+
		"\u0242\u0243\u0001\u0000\u0000\u0000\u0243i\u0001\u0000\u0000\u0000\""+
		"m\u0080\u00a4\u00b3\u00bb\u00c5\u00da\u00de\u00e9\u012e\u0137\u013d\u0149"+
		"\u014b\u0198\u019b\u01a4\u01ad\u01b4\u01c0\u01d4\u01dc\u01e3\u01f5\u01fa"+
		"\u0203\u0212\u0216\u0220\u0229\u0232\u023c\u0240\u0242";
	public static final ATN _ATN =
		new ATNDeserializer().deserialize(_serializedATN.toCharArray());
	static {
		_decisionToDFA = new DFA[_ATN.getNumberOfDecisions()];
		for (int i = 0; i < _ATN.getNumberOfDecisions(); i++) {
			_decisionToDFA[i] = new DFA(_ATN.getDecisionState(i), i);
		}
	}
}