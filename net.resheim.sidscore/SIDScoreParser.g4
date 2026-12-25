parser grammar SIDScoreParser;

options { tokenVocab=SIDScoreLexer; }

@members {
  // Keep PATTERN usable as an existing instrument name outside a declaration.
  private boolean patternAhead() {
    return _input.LA(1) == ID && "PATTERN".equals(_input.LT(1).getText())
        && _input.LA(2) == ID && _input.LA(3) == LBRACE;
  }
}

// --------------------
// Entry point
// --------------------
file
  : stmt* EOF
  ;

// --------------------
// Statements
// --------------------
stmt
  : titleStmt
  | authorStmt
  | releasedStmt
  | tempoStmt
  | timeStmt
  | loopStmt
  | systemStmt
  | importStmt
  | songBlock
  | tableStmt
  | effectStmt
  | instrStmt
  | swingStmt
  | patternDecl
  | voiceBlock
  ;

titleStmt
  : TITLE STRING
  ;

authorStmt
  : AUTHOR STRING
  ;

releasedStmt
  : RELEASED STRING
  ;

tempoStmt
  : TEMPO INT
  ;

timeStmt
  : TIME INT SLASH INT
  ;

swingStmt
  : SWING (INT | OFF)
  ;

systemStmt
  : SYSTEM (PAL | NTSC)
  ;

importStmt
  : IMPORT STRING AS INT
  ;

songBlock
  : TUNE INT LBRACE songStmt* RBRACE
  ;

songStmt
  : titleStmt
  | authorStmt
  | releasedStmt
  | tempoStmt
  | timeStmt
  | loopStmt
  | systemStmt
  | swingStmt
  | effectStmt
  | patternDecl
  | voiceBlock
  ;

// --------------------
// Effects
// --------------------
effectStmt
  : EFFECT ID LBRACE effectBodyStmt* RBRACE
  ;

effectBodyStmt
  : effectVoiceStmt
  | effectLengthStmt
  | effectPriorityStmt
  | effectRetriggerStmt
  | effectStep
  ;

effectVoiceStmt
  : VOICE effectVoice
  ;

effectVoice
  : INT
  | ANY
  ;

effectLengthStmt
  : EFFECT_LENGTH INT TICKS
  ;

effectPriorityStmt
  : PRIORITY INT
  ;

effectRetriggerStmt
  : RETRIGGER effectRetriggerMode
  ;

effectRetriggerMode
  : RESTART
  | IGNORE
  | STEAL
  ;

effectStep
  : effectAssignment effectTick?
  | effectSweep
  | effectGroup
  ;

effectTick
  : AT INT
  ;

effectGroup
  : (ATK | FRAME) INT LBRACE effectAssignment* RBRACE
  ;

effectAssignment
  : WAVE EQ waveList
  | GATE EQ onOff
  | SYNC EQ onOff
  | RING EQ onOff
  | RESET
  | PITCH EQ NOTE
  | FREQ EQ numericValue
  | PW EQ numericValue
  | HIPULSE EQ numericValue
  | LOWPULSE EQ numericValue
  | ADSR EQ INT COMMA INT COMMA INT COMMA INT
  | ATTACK EQ INT
  | DECAY EQ INT
  | SUSTAIN EQ INT
  | RELEASE EQ INT
  | FILTER EQ filterSpec
  | FILTERROUTE EQ numericValue
  | CUTOFF EQ numericValue
  | RES EQ INT
  | VOLUME EQ INT
  ;

effectSweep
  : effectSweepParam effectSweepValue TO effectSweepValue AT INT effectSweepCurve?
  ;

effectSweepParam
  : PITCH
  | FREQ
  | PW
  | CUTOFF
  | VOLUME
  ;

effectSweepValue
  : NOTE
  | numericValue
  ;

effectSweepCurve
  : LINEAR
  | EXP
  | LOG
  | STEP
  ;

numericValue
  : HEX
  | INT
  ;

// --------------------
// Instruments
// --------------------
instrStmt
  : INSTR ID (STRING | instrParam+)
  ;

instrParam
  : WAVE EQ waveList
  | ADSR EQ INT COMMA INT COMMA INT COMMA INT
  | PW   EQ (HEX | INT)
  | HIPULSE EQ (HEX | INT)
  | LOWPULSE EQ (HEX | INT)
  | FILTER EQ filterSpec
  | CUTOFF EQ (HEX | INT)
  | RES EQ INT
  | GATE EQ gateMode
  | GATEMIN EQ INT
  | WAVESEQ EQ ID
  | PWMIN EQ (HEX | INT)
  | PWMAX EQ (HEX | INT)
  | PWSWEEP EQ signedInt
  | PWSEQ EQ ID
  | FILTERSEQ EQ ID
  | GATESEQ EQ ID
  | PITCHSEQ EQ ID
  | VIBRATO EQ INT COMMA INT COMMA INT COMMA INT
  | SYNC EQ onOff
  | RING EQ onOff
  ;

signedInt
  : (PLUS | MINUS)? INT
  ;

waveList
  : WAVEVAL (PLUS WAVEVAL)*
  ;

onOff
  : ON
  | OFF
  ;

gateMode
  : RETRIGGER
  | LEGATO
  ;

filterSpec
  : OFF
  | filterList
  ;

filterList
  : filterMode (PLUS filterMode)*
  ;

filterMode
  : LP
  | BP
  | HP
  ;


// --------------------
// Tables (wave/pw/gate/pitch/filter)
// --------------------
tableStmt
  : TABLE ID ID LBRACE tableStep* RBRACE
  ;

tableStep
  : tableValue AT tableDuration
  | tableValue HOLD
  | tableCtrl AT tableDuration
  | tableCtrl HOLD
  | LOOP
  ;

tableValue
  : waveList
  | ON
  | OFF
  | HEX
  | signedInt
  | INT
  ;

tableDuration
  : INT
  | HOLD
  ;

tableCtrl
  : tableCtrlItem+
  ;

tableCtrlItem
  : WAVE EQ waveList
  | NOTEK EQ noteSpec
  | GATE EQ onOff
  | RING EQ onOff
  | SYNC EQ onOff
  | RESET
  ;

noteSpec
  : NOTE
  | signedInt
  | OFF
  ;

// --------------------
// Voices
// --------------------
patternDecl
  : {patternAhead()}? ID name=ID LBRACE voiceItem+ RBRACE
  ;

voiceBlock
  : VOICE INT ID COLON voiceItem*
  ;

// Voice items are linear tokens plus scoped constructs.
voiceItem
  : OCTAVE
  | LENGTH
  | GT
  | LT
  | swingStmt
  | tempoStmt
  | {!patternAhead()}? instrumentChange
  | AT ID
  | noteOrRestOrHit
  | AMP
  | legatoScope
  | tuplet
  | repeat
  ;

// Both forms resolve against the score's instrument map after all declarations.
instrumentChange
  : (INSTR EQ)? ID
  ;

noteOrRestOrHit
  : NOTE
  | REST
  | HIT
  ;

// --------------------
// Scopes
// --------------------
legatoScope
  : LEG_START voiceItem* LEG_END
  ;

tuplet
  : TUPLET_START voiceItem* RBRACE
  ;

// Repeat: "( ... )xN" where ")xN" is token REPEAT_END
repeat
  : LPAREN voiceItem* REPEAT_END
  ;
  

// Contextual keywords keep existing instrument and table names valid.
loopStmt
  : LOOP kind=ID (first=INT (TO last=INT)? (times=ID count=INT)?)?
  ;
