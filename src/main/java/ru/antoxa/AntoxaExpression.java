package ru.antoxa;

import net.minecraft.util.Mth;

/** Per entity, never on the renderer shared by every companion. */
final class AntoxaExpression {
    float smile, anger, sick, alert, blink, gaze, yawn, glance, sleep, action;
    int pose;
    private int nextBlink, nextLook, idleAge;
    private float aim;

    void tick(AntoxaEntity e) {
        int now = e.tickCount;
        if (now >= nextBlink) nextBlink = now + 52 + e.getRandom().nextInt(86);
        if (now >= nextLook) {
            nextLook = now + 24 + e.getRandom().nextInt(52);
            aim = e.getRandom().nextFloat() - .5F;
        }
        blink = Mth.approach(blink, nextBlink-now < 4 ? 1 : 0, .4F);
        gaze = Mth.approach(gaze, aim, .09F);
        smile = Mth.approach(smile, e.reaction()==AntoxaEntity.SMILE ? 1 : 0, .13F);
        sick = Mth.approach(sick, e.reaction()==AntoxaEntity.SICK ? 1 : 0, .09F);
        anger = Mth.approach(anger, e.reaction()==AntoxaEntity.FROWN ? 1 : 0, .12F);
        alert = Mth.approach(alert, e.alert() ? 1 : 0, .12F);
        sleep = Mth.approach(sleep, e.homePose()==AntoxaHomeGoal.SLEEP ? 1 : 0, .10F);
        if (action == 0) pose = e.homePose();
        action = Mth.approach(action, pose == e.homePose() && pose != 0 ? 1 : 0, .14F);
        idleAge = e.idle()==0 ? 0 : idleAge+1;
        yawn = Mth.approach(yawn, e.idle()==1 && idleAge<46 ? 1 : 0, .08F);
        glance = Mth.approach(glance, e.idle()==2 ? Mth.sin(idleAge*.112F)*.65F : 0, .09F);
    }
}
