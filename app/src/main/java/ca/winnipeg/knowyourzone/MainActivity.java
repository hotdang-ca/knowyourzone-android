package ca.winnipeg.knowyourzone;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.support.v7.app.AlertDialog;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.Toolbar;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.crashlytics.android.Crashlytics;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import ca.winnipeg.knowyourzone.classes.FlipAnimation;
import ca.winnipeg.knowyourzone.classes.InternalStorage;
import ca.winnipeg.knowyourzone.classes.SnowZone;
import io.fabric.sdk.android.Fabric;

public class MainActivity extends AppCompatActivity {

    // Should go in XML for localization
    public static final String LOCATION_NOT_AVAILABLE = "Location not available.";
    public static final String LOCATION_FOUND = "Location Found!";
    public static final String NO_SNOW_ZONE_FOUND = "No valid zone letter found yet.";

    public static final String API_URL_PARKING_BAN_STATUS = "https://cis.hotdang.ca/snowzone_in_effect.php";
    public static final String API_URL_GET_ZONE = "https://cis.hotdang.ca/cisproxy_getter.php";

    public static final String URL_PARAM_LAT = "lat";
    public static final String URL_PARAM_LNG = "lon";

    public static final String CURRENT_BAN = "currentBan";
    public static final String JSON_KEY_ROOT = "zone";
    public static final String STORAGE_KEY = "SnowZones";

    public static final String PERMISSION_FINE_LOCATION = "android.permission.ACCESS_FINE_LOCATION";

    public static final String APP_TAG = "KnowYourZone";
    public static final String PREF_TAG_UID = "uid";
    public static final String PREF_TAG_LAST_LAT = "lat";
    public static final String PREF_TAG_LAST_LNG = "lng";
    public static final String PREF_TAG_MODE = "mode";

    public static final String EXTRA_TAG_LAT = "lat";
    public static final String EXTRA_TAG_LNG = "lng";
    public static final String SNOW_ZONE_DISCLAIMER = "This app is meant to find your City of Winnipeg Snow Zone letter, as well as some other details. \n\nThe detected \"Snow Zone\" is based on geographic location data provided by your cellular device, and is only as accurate as that data provides. To properly determine your zone, you may need to Refresh, Refine, or confirm your address.\n\nWritten in Winnipeg by:\nJames Robert Perih\nHot Dang Interactive\nhttp://cis.hotdang.ca/";

    double mLastLat;
    double mLastLng;

    SnowZone snowZone;
    String uid;
    LocationManager locationManager;
    ZoneLocationListener zoneLocationListener;
    Integer mCurrentMode;

    public static final int MAP_REQUEST_CODE = 100;
    public static final int PERMISSIONS_REQUEST_FINE_LOCATION = 101;

    public static final int WINTER_MODE = 103;
    public static final int SUMMER_MODE = 102;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Fabric.with(this, new Crashlytics());
        setContentView(R.layout.activity_main);

        getMode();
        setBackgroundForMode(mCurrentMode);

        Toolbar toolbar = (Toolbar)findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        uid = getStoredUID();
        getLastLatLong();

        getSnowZoneFromStorage();
        initUi();

    }

    public void onCardClick(View view) {
        flipCard();
    }

    public void onRefineClick(View view) {
        showMapPicker();
    }

    public void setBackgroundForMode(Integer mode) {
        RelativeLayout rootLayout = (RelativeLayout) findViewById(R.id.main_activity_root);
        if (rootLayout != null) {
            rootLayout.setBackgroundResource(mode == SUMMER_MODE ? R.drawable.green_bg : R.drawable.background);
        }
    }

    public void onSummerClicked(View view) {
        mCurrentMode = SUMMER_MODE;
        putMode(mCurrentMode);
        setBackgroundForMode(mCurrentMode);

        if (snowZone != null) {
            displayZoneLetter(snowZone);
        }
    }

    public void onWinterClicked(View view) {
        mCurrentMode = WINTER_MODE;
        putMode(mCurrentMode);
        setBackgroundForMode(mCurrentMode);

        if (snowZone != null) {
            displayZoneLetter(snowZone);
        }
    }

    private void flipCard() {
        View rootLayout = (View) findViewById(R.id.layout_container);
        View front = (View) findViewById(R.id.zone_layout);
        View back = (View) findViewById(R.id.details_layout);

        FlipAnimation flipAnimation = new FlipAnimation(front, back);

        if (front.getVisibility() == View.GONE) {
            flipAnimation.reverse();
        }
        rootLayout.startAnimation(flipAnimation);
    }

    private void getMode() {
        SharedPreferences sharedPref = MainActivity.this.getPreferences(Context.MODE_PRIVATE);
        int mode = (int)sharedPref.getInt(PREF_TAG_MODE, WINTER_MODE);
        mCurrentMode = mode;
    }

    private void putMode(Integer mode) {
        SharedPreferences sharedPref = MainActivity.this.getPreferences(Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.putInt(PREF_TAG_MODE, mCurrentMode);
        editor.commit();
    }

    private void getLastLatLong() {
        SharedPreferences sharedPref = MainActivity.this.getPreferences(Context.MODE_PRIVATE);
        double storedLat = (double)sharedPref.getFloat(PREF_TAG_LAST_LAT, 0);
        double storedLng = (double)sharedPref.getFloat(PREF_TAG_LAST_LNG, 0);
        mLastLat = storedLat;
        mLastLng = storedLng;
    }

    private void putLastLatLong(double lat, double lng) {
        mLastLat = lat;
        mLastLng = lng;

        SharedPreferences sharedPref = MainActivity.this.getPreferences(Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.putFloat(PREF_TAG_LAST_LAT, (float) lat);
        editor.putFloat(PREF_TAG_LAST_LNG, (float) lng);
        editor.commit();
    }

    public String getStoredUID() {
        SharedPreferences sharedPref = MainActivity.this.getPreferences(Context.MODE_PRIVATE);
        String storedUid = sharedPref.getString(PREF_TAG_UID, null);
        if (storedUid == null) {
            storedUid = UUID.randomUUID().toString();
            SharedPreferences.Editor editor = sharedPref.edit();
            editor.putString(PREF_TAG_UID, storedUid);
            editor.commit();
        }

        return storedUid;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // i'll make a fancy menu later, for settings.
        // TODO: another view for setting options, and a menu item to get to those options
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle item selection
        switch (item.getItemId()) {
            // our settings button as defined in menu/activity_main.xml
            case R.id.action_picker:
                showMapPicker();
                return true;
            case R.id.action_refresh:
                // refresh
                getLocation(false);
                return true;
            case R.id.action_share:
                // share
                shareResult();
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    public void showMapPicker() {
        Intent intent = new Intent(this, MapPickerActivity.class);

        if (mLastLat != 0 && mLastLng != 0) {
            intent.putExtra(EXTRA_TAG_LAT, mLastLat);
            intent.putExtra(EXTRA_TAG_LNG, mLastLng);
        }

        startActivityForResult(intent, MAP_REQUEST_CODE);
    }

    // TODO: move somewhere else
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == MAP_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            double lat = data.getDoubleExtra(EXTRA_TAG_LAT, 0);
            double lng = data.getDoubleExtra(EXTRA_TAG_LNG, 0);
            mLastLat = lat;
            mLastLng = lng;
            putLastLatLong(lat, lng);

            Log.d(APP_TAG, "Map Result: Lat: " + lat + "Lng: " + lng);

            requestWithLatLng(Double.toString(lat), Double.toString(lng), uid, getApplication());
        }
    }

    public void shareResult() {
        if (snowZone != null) {
            Intent sendIntent = new Intent();
            sendIntent.setAction(Intent.ACTION_SEND);
            sendIntent.putExtra(Intent.EXTRA_TEXT, snowZone.shareText());
            sendIntent.setType("text/plain");
            startActivity(sendIntent);
        } else {
            Toast.makeText(getApplicationContext(), NO_SNOW_ZONE_FOUND, Toast.LENGTH_LONG).show();
            Log.e(APP_TAG, NO_SNOW_ZONE_FOUND);
        }
    }

    public void searchForZone() {
        // reset UI
        ProgressBar progressBar = (ProgressBar) findViewById(R.id.progressBar);
        progressBar.setVisibility(View.VISIBLE);
        getLocation(true);
    }

    public void getLocation(Boolean getCached) {
        snowZone = null;
        displayZoneLetter(snowZone);
        populateFieldsWithSnowZone(snowZone);

        findViewById(R.id.detailsButton).setVisibility(View.GONE);
        findViewById(R.id.refineButton).setVisibility(View.GONE);

        ProgressBar progressBar = (ProgressBar) findViewById(R.id.progressBar);
        progressBar.setVisibility(View.VISIBLE);

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        zoneLocationListener = new ZoneLocationListener();

        int res = getApplication().checkCallingOrSelfPermission(PERMISSION_FINE_LOCATION);
        if (res == PackageManager.PERMISSION_GRANTED) {
            if (getCached) {
                Location lastKnownLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (lastKnownLocation != null) {
                    Toast.makeText(getApplicationContext(), LOCATION_FOUND, Toast.LENGTH_SHORT).show();

                    String longitude = String.valueOf(lastKnownLocation.getLongitude());
                    String latitude = String.valueOf(lastKnownLocation.getLatitude());

                    mLastLat = lastKnownLocation.getLatitude();
                    mLastLng = lastKnownLocation.getLongitude();

                    requestWithLatLng(latitude, longitude, uid, getApplicationContext());
                }
            } else {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000, 10, zoneLocationListener);
            }

        } else {
            Toast.makeText(getApplication(), LOCATION_NOT_AVAILABLE, Toast.LENGTH_LONG).show();
        }

    }
    public void initUi() {
        ProgressBar progressBar = (ProgressBar) findViewById(R.id.progressBar);
        progressBar.setVisibility(View.GONE);

        requestParkingBan(getApplicationContext());
        if (snowZone == null) {
            // probably the first time running. lets show a disclaimer.
            showDisclaimerDialogWithMessage(SNOW_ZONE_DISCLAIMER);
            searchForZone();
        }

        Button infoButton = (Button)findViewById(R.id.infoButton);
        infoButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDisclaimerDialogWithMessage(SNOW_ZONE_DISCLAIMER);
            }
        });
    }

    void showDisclaimerDialogWithMessage(String message) {
        new AlertDialog.Builder(MainActivity.this)
                .setTitle("About Know Your Zone")
                .setMessage(SNOW_ZONE_DISCLAIMER)
                .setPositiveButton("Got it!", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                })
                .setIcon(android.R.drawable.ic_dialog_info)
                .show();
    }
    public void requestParkingBan(Context context) {
        RequestQueue queue = Volley.newRequestQueue(context);
        StringRequest stringRequest = new StringRequest(Request.Method.GET, API_URL_PARKING_BAN_STATUS, new Response.Listener<String>() {
            @Override
            public void onResponse(String response) {
                populateFieldWithParkingBanString(response);
            }
        }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.e(APP_TAG, "Error retrieving parking ban text: " + error.getLocalizedMessage());
            }
        });

        queue.add(stringRequest);
    }

    public void parseCityHtml(final String response, Context context) {
        String url = "https://cis.hotdang.ca/cisproxy_getter.dev.php";
        // TODO: add the string response

        RequestQueue queue = Volley.newRequestQueue(context);

        StringRequest stringRequest = new StringRequest(
                Request.Method.POST, url,
                new Response.Listener<String>() {

            @Override
            public void onResponse(String response) {
                ProgressBar progressBar = (ProgressBar) findViewById(R.id.progressBar);
                progressBar.setVisibility(View.GONE);
                makeSnowZoneFromJSON(response);
            }
        }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.e(APP_TAG, "Error retrieving snow zone info: " + error.getLocalizedMessage());
            }
        }) {
            @Override
            protected Map<String, String> getParams() throws AuthFailureError {
                Map<String,String> params = new HashMap<String,String>();
                try {
                    params.put("prefetched_data", URLEncoder.encode(response, "UTF-8"));
                    params.put("table_index", "9");
                } catch (UnsupportedEncodingException e) {
                    params.put("prefetched_data", response);
                }
                return params;
            }
        };

        queue.add(stringRequest);
    }
    public void requestWithLatLng(String lat, String lng, String uid, final Context context) {
        // don't need location anymore, Remove the listener you previously added
        if (zoneLocationListener != null) {
            locationManager.removeUpdates(zoneLocationListener);
        }

        // Instantiate the RequestQueue.
        RequestQueue queue = Volley.newRequestQueue(context);
        String url = String.format("http://cms00asa1.winnipeg.ca/AddressInfo.jsp?js=y&lat=%s&lon=%s",
                lat,
                lng);

        // Request a string response from the provided URL.
        StringRequest stringRequest = new StringRequest(Request.Method.GET, url, new Response.Listener<String>() {
            @Override
            public void onResponse(String cityResponse) {
                parseCityHtml(cityResponse, context);
            }
        }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.e(APP_TAG, "Error retrieving snow zone info: " + error.getLocalizedMessage());
            }
        }) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                Map<String, String> headers = new HashMap<String, String>();
                headers.put("User-Agent", "KnowYourZone/9");

                return headers;
            }
        };

        queue.add(stringRequest);
    }

    public void displayZoneLetter(SnowZone zone) {
        final TextView txtZoneLetter = (TextView)findViewById(R.id.zoneLetterTextView);
        final TextView txtZoneCaption = (TextView)findViewById(R.id.yourSnowZoneIsLabel);
        final TextView txtYourSnowZoneIs = (TextView)findViewById(R.id.yourSnowZoneIsLabel);

        boolean isSummer = mCurrentMode == SUMMER_MODE;

        if (snowZone == null) {
            txtZoneLetter.setText("");
            findViewById(R.id.detailsButton).setVisibility(View.GONE);
            findViewById(R.id.refineButton).setVisibility(View.GONE);

        } else {
            txtZoneLetter.setText(isSummer ? zone.insectMgmtZone : zone.snowZoneLetter);
            txtZoneCaption.setText(isSummer ? "Your Insect Management Zone Is..." : "Your Snow Zone Is...");

            findViewById(R.id.detailsButton).setVisibility(View.VISIBLE);
            findViewById(R.id.refineButton).setVisibility(View.VISIBLE);
        }

        if (txtZoneLetter.length() > 20) {
            txtYourSnowZoneIs.setVisibility(View.GONE);
            txtZoneLetter.setTextSize(14.0F);
        } else {
            txtYourSnowZoneIs.setVisibility(View.VISIBLE);
            txtZoneLetter.setTextSize(120.0F);
        }

        int color = isSummer ? R.color.black : R.color.white;
        txtZoneLetter.setTextColor(getResources().getColor(color));
        txtZoneCaption.setTextColor(getResources().getColor(color));
        txtYourSnowZoneIs.setTextColor(getResources().getColor(color));


        findViewById(R.id.detailsButton).setVisibility(View.VISIBLE);
        findViewById(R.id.refineButton).setVisibility(View.VISIBLE);
    }

    public void populateFieldWithParkingBanString(String jsonString) {
        JSONObject result;
        String banText;
        TextView parkingBanTextView = (TextView) findViewById(R.id.parkingBanTextView);

        try {
            result = new JSONObject(jsonString);
            banText = result.getString(CURRENT_BAN);

            if (banText != null) {
                parkingBanTextView.setText(banText);
            }
        } catch (JSONException e) {
            parkingBanTextView.setText("");
        }
    }

    public void makeSnowZoneFromJSON(String jsonString) {
        JSONObject result;
        JSONArray zones;
        JSONObject zone;

        try {
            result = new JSONObject(jsonString);
            zones = result.getJSONArray(JSON_KEY_ROOT);
            zone = zones.getJSONObject(0) ;

            if (zone != null) {
                snowZone = new SnowZone(zone);
                saveSnowZoneToStorage(snowZone);

                populateFieldsWithSnowZone(snowZone);
            }
        } catch (JSONException e) {
            Log.e(APP_TAG, "Error parsing json: " + e.getLocalizedMessage());
        }
    }

    private void saveSnowZoneToStorage(SnowZone savedSnowZone) {
        List<SnowZone> snowZones = new ArrayList<SnowZone>();
        snowZones.add(savedSnowZone);
        try {
            InternalStorage.writeObject(this, STORAGE_KEY, snowZones);
        } catch (IOException e) {
            Log.d(APP_TAG, "Error saving: " + e.getLocalizedMessage());
        }
    }

    private void getSnowZoneFromStorage() {
        // Retrieve the list from internal storage
        try {
            List<SnowZone> cachedEntries = (List<SnowZone>) InternalStorage.readObject(this, STORAGE_KEY);
            for (SnowZone snowZone : cachedEntries) {
                Log.d(APP_TAG, "Found saved entry: [" + snowZone.snowZoneLetter + "]");
            }

            if (cachedEntries.size() > 0) {
                snowZone = cachedEntries.get(0);
                populateFieldsWithSnowZone(snowZone);
            }

        } catch (ClassNotFoundException e) {
            Log.d(APP_TAG, "Error retrieving: " +e.getLocalizedMessage());
        } catch (IOException e) {
            Log.d(APP_TAG, "Error retrieving: " + e.getLocalizedMessage());
        }
    }

    private void populateFieldsWithSnowZone(final SnowZone zone) {

        boolean isSummer = mCurrentMode == SUMMER_MODE;

        TextView addressTextView = (TextView)findViewById(R.id.addressTextView);
        TextView communityTextView = (TextView)findViewById(R.id.communityTextField);

        TextView wasteDayTextView = (TextView)findViewById(R.id.wasteCollectionDayTextView);
        TextView wasteLocationTextView = (TextView)findViewById(R.id.wasteCollectionLocationTextView);
        TextView zoningTextView = (TextView) findViewById(R.id.zoningTextView);
        TextView parkingTextView = (TextView) findViewById(R.id.parkingZoneTextView);
        TextView electoralWardTextView = (TextView) findViewById(R.id.electoralWardNameTextView);
        TextView councellorNameTextView = (TextView) findViewById(R.id.councellorNameTextView);
        TextView plowScheduleTextView = (TextView) findViewById(R.id.plowScheduleTextView);


        Button councillorPhoneButton = (Button)findViewById(R.id.phoneNumberButton);
        Button councillorUrlButton = (Button) findViewById(R.id.websiteButton);

        displayZoneLetter(zone);

        if (zone == null) {
            displayZoneLetter(snowZone);
            addressTextView.setText("");
            communityTextView.setText("");
            plowScheduleTextView.setText("");
            wasteDayTextView.setText("");
            wasteLocationTextView.setText("");
            electoralWardTextView.setText("");
            councellorNameTextView.setText("");
            councillorPhoneButton.setText("");
            councillorPhoneButton.setVisibility(View.GONE);
            councillorUrlButton.setVisibility(View.GONE);
            zoningTextView.setText("");
            parkingTextView.setText("");
        } else {
            addressTextView.setText(zone.nearAddress);
            communityTextView.setText(zone.electoralWard);
            wasteDayTextView.setText(zone.garbageDay);
            wasteLocationTextView.setText(zone.pickupLocation);
            electoralWardTextView.setText(zone.electoralWard);
            councellorNameTextView.setText(zone.councellorName);
            councillorPhoneButton.setText(zone.councellorPhone);
            councillorPhoneButton.setVisibility(View.VISIBLE);
            councillorPhoneButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String uri = "tel:+1" + zone.councellorPhone.trim();
                    Intent intent = new Intent(Intent.ACTION_DIAL);
                    intent.setData(Uri.parse(uri));
                    startActivity(intent);
                }
            });

            councillorUrlButton.setVisibility(View.GONE);
            councillorUrlButton.setText("Visit Website");
            councillorUrlButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String uri = zone.councellorUrl.trim();
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                    startActivity(intent);
                }
            });

            zoningTextView.setText(zone.zoningInfo());
            parkingTextView.setText(zone.parkingZone);

            if (zone.snowZoneLetter.length() > 10) {
                // it's not quite a zone, lets get rid of the margin
                LinearLayout.LayoutParams p = (LinearLayout.LayoutParams)plowScheduleTextView.getLayoutParams();
                p.topMargin = 0;
                plowScheduleTextView.setLayoutParams(p);
            } else {
                // it's a zone. Do it the margin
                LinearLayout.LayoutParams p = (LinearLayout.LayoutParams)plowScheduleTextView.getLayoutParams();
                p.topMargin = -32;
                plowScheduleTextView.setLayoutParams(p);
            }

            if (zone.plowSchedule.length() > 1) {
                plowScheduleTextView.setText(zone.plowSchedule);
                plowScheduleTextView.setVisibility(View.VISIBLE);
            } else {
                plowScheduleTextView.setText("");
                plowScheduleTextView.setVisibility(View.GONE);
            }

        }

        int color = isSummer ? R.color.black : R.color.white;
        addressTextView.setTextColor(getResources().getColor(color));
        communityTextView.setTextColor(getResources().getColor(color));

    }

    private class ZoneLocationListener implements LocationListener {
        @Override
        public void onLocationChanged(Location loc) {
            Toast.makeText(getApplicationContext(), LOCATION_FOUND, Toast.LENGTH_SHORT).show();

            String longitude = String.valueOf(loc.getLongitude());
            String latitude = String.valueOf(loc.getLatitude());
            putLastLatLong(loc.getLatitude(), loc.getLongitude());

            mLastLat = loc.getLatitude();
            mLastLng = loc.getLongitude();

            requestWithLatLng(latitude, longitude, uid, getApplicationContext());

        /*------- To get city name from coordinates -------- */
//            String cityName = null;
//            Geocoder gcd = new Geocoder(getBaseContext(), Locale.getDefault());
//            List<Address> addresses;
//            try {
//                addresses = gcd.getFromLocation(loc.getLatitude(),
//                        loc.getLongitude(), 1);
//                if (addresses.size() > 0)
//                    System.out.println(addresses.get(0).getLocality());
//                cityName = addresses.get(0).getLocality();
//            }
//            catch (IOException e) {
//                e.printStackTrace();
//            }
//            String s = longitude + "\n" + latitude + "\n\nMy Current City is: "
//                    + cityName;
//            editLocation.setText(s);
        }

        @Override
        public void onProviderDisabled(String provider) {}

        @Override
        public void onProviderEnabled(String provider) {}

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {}
    }
}
