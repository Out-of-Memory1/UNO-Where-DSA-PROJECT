package com.unor.unowhere.data;

/**
 * Thrown when the campus data files cannot be read or contain a mistake.
 * The message always names the file and line number so the problem can be
 * corrected in a spreadsheet quickly.
 */
public class CampusDataException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CampusDataException(String message) {
        super(message);
    }

    public CampusDataException(String fileName, int lineNumber, String problem) {
        super(fileName + " line " + lineNumber + ": " + problem);
    }

    public CampusDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
