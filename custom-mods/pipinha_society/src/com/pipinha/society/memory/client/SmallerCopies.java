package com.pipinha.society.memory.client;

/** A sprite that can drop its reduced copies (mipmaps) once they are on the graphics card. */
public interface SmallerCopies {
    /** Frees them and returns the bytes freed. */
    long pipinha$dropSmallerCopies();
}
