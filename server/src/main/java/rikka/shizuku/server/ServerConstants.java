package rikka.shizuku.server;

public class ServerConstants {

    public static final int MANAGER_APP_NOT_FOUND = 50;

    /**
     * What apps using the Shizuku API request in their manifest. Only a marker here: this app does not
     * declare the permission, so another app could, with any protection level, and hold it at will.
     * Never use the state of this permission to decide on access, only {@link ShizukuConfigManager}.
     */
    public static final String PERMISSION = "moe.shizuku.manager.permission.API_V23";
    public static final String MANAGER_APPLICATION_ID = "dev.itzzexcel.nadazuku";
    public static final String MANAGER_PERMISSION = MANAGER_APPLICATION_ID + ".permission.MANAGER";
    public static final String REQUEST_PERMISSION_ACTION = MANAGER_APPLICATION_ID + ".intent.action.REQUEST_PERMISSION";

    public static final int BINDER_TRANSACTION_getApplications = 10001;
}
