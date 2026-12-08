package com.unor.unowhere.algorithm;

/** Why a path search ended the way it did. */
public enum PathSearchOutcome {

    /** A route that satisfies every rule of the chosen preference was found. */
    FOUND,

    /**
     * Covered preference only: no fully covered route exists, so the search
     * was repeated with uncovered walkways allowed but penalised. The route
     * returned is the one with the least exposed walking.
     */
    FOUND_WITH_FALLBACK,

    /** No sequence of permitted walkways connects the two buildings. */
    UNREACHABLE
        }
