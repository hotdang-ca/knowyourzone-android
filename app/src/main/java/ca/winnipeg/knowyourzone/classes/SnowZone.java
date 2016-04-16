package ca.winnipeg.knowyourzone.classes;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;

import ca.winnipeg.knowyourzone.MainActivity;
/**
 * Created by jperih on 2015-11-28.
 */
public class SnowZone implements Serializable {
    public String snowZoneLetter;
    public String nearAddress;
    public String zoningCode;
    public String zoningDescription;
    public String parkingZone;
    public String councellorName;
    public String councellorPhone;
    public String councellorUrl;
    public String electoralWard;
    public String pickupLocation;
    public String garbageDay;
    public String plowSchedule;
    public String insectMgmtZone;


    public SnowZone(JSONObject snowZoneJsonObject) {
        try {
            this.insectMgmtZone = snowZoneJsonObject.getString("insectMgmtZone");
        } catch (JSONException e) {
            this.insectMgmtZone = "";
        }

        try {
            this.snowZoneLetter = snowZoneJsonObject.getString("snowZone");
        } catch (JSONException e) {
            this.snowZoneLetter = "The snow zone could not be found at this time.";
        }

        try {
            this.nearAddress = snowZoneJsonObject.getString("nearAddress");
        } catch (JSONException e) {
            this.nearAddress = "Unknown Address";
        }

        try {
            this.garbageDay = snowZoneJsonObject.getString("garbageDay");
        } catch (JSONException e) {
            this.garbageDay = "Unknown Garbage Day";
        }

        try {
            this.pickupLocation = snowZoneJsonObject.getString("pickupLocation");
        } catch (JSONException e) {
            this.pickupLocation = "Unknown Pickup Location";
        }

        try {
            this.electoralWard = snowZoneJsonObject.getString("electoralWard");
        } catch (JSONException e) {
            this.electoralWard = "Unknown Ward";
        }

        try {
            this.councellorName = snowZoneJsonObject.getString("councellorName");
        } catch (JSONException e) {
            this.councellorName = " ";
        }

        try {
            this.councellorPhone = snowZoneJsonObject.getString("councellorPhone");
        } catch (JSONException e) {
            this.councellorPhone = " ";
        }

        try {
            this.councellorUrl = snowZoneJsonObject.getString("councellorUrl");
        } catch (JSONException e) {
            this.councellorUrl = "";
        }

        try {
            this.zoningCode = snowZoneJsonObject.getString("zoningCode");
        } catch (JSONException e) {
            this.zoningCode = "";
        }

        try {
            this.zoningDescription = snowZoneJsonObject.getString("zoningDescription");
        } catch (JSONException e) {
            this.zoningDescription = "";
        }
        try {
            this.parkingZone = snowZoneJsonObject.getString("parkingZone");
        } catch (JSONException e) {
            this.parkingZone = "";
        }

        try {
            this.plowSchedule = snowZoneJsonObject.getString("plowSchedule");
        } catch (JSONException e) {
            this.plowSchedule = "";
        }
    }

    public String zoningInfo() {
        return this.zoningCode + "\n" + this.zoningDescription;
    }

    public String shareText() {
        return "I found my Winnipeg Zone Letter: "
                + this.snowZoneLetter
                + ". \n\nI used the KnowYourZone App, for Android and iOS, powered by Hot Dang Interactive Media.\nFor More information, visit http://cis.hotdang.ca/";
    }


}
