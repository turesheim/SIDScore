// PAL test host. Keys 1-9, B and C trigger individual effects. Space toggles bursts.
// The headless runner calls the same tick routine via the $1000 vectors.
BasicUpstart2(start)
*=$0810
start:
    lda #5
    jsr Score.init
    lda #0
    sta burst
    sta frame
    sta $d020
next:
    jsr $ffe4
    cmp #$20
    bne digit
    lda burst
    eor #1
    sta burst
    jmp idle
digit:
    cmp #$42
    beq magnet
    cmp #$43
    beq extraBall
    sec
    sbc #$31
    cmp #9
    bcs idle
    tay
    lda keys,y
    ldx #0
    cpy #8
    bne wait
    inx
    jmp wait
magnet:
    ldx #2
    bne powerup
extraBall:
    ldx #4
powerup:
    lda #0
    jmp wait
idle:
    lda #0
    ldx #0
    ldy burst
    beq wait
    ldy frame
    bne wait
    lda #$0b
wait:
    // Wait for the next frame, then measure the dispatch and player together.
    bit $d011
    bpl wait
top:
    bit $d011
    bmi top
    sei
    inc $d020
    jsr tick
    dec $d020
    cli
    inc frame
    lda frame
    and #7
    sta frame
    jmp next
keys: .byte 1,2,4,8,16,32,64,128,0
burst: .byte 0
frame: .byte 0

*=$1000
.word Score.init, tick, Score.play, Score.sfx_owner
tick:
    sta requests
    stx requestsHi
    lsr requests
    bcc !+
    jsr Score.tune6.effect_Launch
!:  lsr requests
    bcc !+
    jsr Score.tune6.effect_PaddleHit
!:  lsr requests
    bcc !+
    jsr Score.tune7.effect_PaddlePower
!:  lsr requests
    bcc !+
    jsr Score.tune7.effect_BrickScore
!:  lsr requests
    bcc !+
    jsr Score.tune8.effect_BallLost
!:  lsr requests
    bcc !+
    jsr Score.tune8.effect_PaddleShrink
!:  lsr requests
    bcc !+
    jsr Score.tune9.effect_LevelStart
!:  lsr requests
    bcc !+
    jsr Score.tune9.effect_PaddleGrow
!:  lsr requestsHi
    bcc !+
    jsr Score.tune10.effect_ExtraLife
!:  lsr requestsHi
    bcc !+
    jsr Score.tune11.effect_Magnet
!:  lsr requestsHi
    bcc !+
    jsr Score.tune12.effect_ExtraBall
!:  jmp Score.play
requests: .byte 0
requestsHi: .byte 0

*=$1800
#import "score.asm"
