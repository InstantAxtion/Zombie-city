package com.instantaxtion.zombiesandbox;

/**
 * ((1.0) Desktop) Which kind of machine the game is on. The desktop version sets DESKTOP before anything else loads,
 * and the limits below are bigger there: more people, more effects, more of everything at once.
 */
final class Platform {
    private Platform() { }

    /** Set by the desktop launcher before the game starts; never on a phone. */
    static boolean DESKTOP;

    /** The phone's limit, or the desktop's. */
    static int big(int phone, int desktop) {
        return DESKTOP ? desktop : phone;
    }
}
