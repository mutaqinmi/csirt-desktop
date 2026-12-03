package cyberrespond.exception;

import java.io.IOException;

public class EksporGagalException extends Exception {

    public EksporGagalException(String message, IOException cause) {
        super(message, cause);
    }
}
