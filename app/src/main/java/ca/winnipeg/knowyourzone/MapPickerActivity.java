package ca.winnipeg.knowyourzone;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.Toolbar;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.gms.common.api.GoogleApiClient;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

import ca.winnipeg.knowyourzone.classes.SnowZone;

public class MapPickerActivity extends AppCompatActivity implements OnMapReadyCallback, GoogleMap.OnMapClickListener {

    private GoogleMap mMap; // Might be null if Google Play services APK is not available.
    private GoogleApiClient mGoogleApiClient;
    private LatLng mLastLatLng;
    private SnowZone snowZone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map_picker);

        Toolbar toolbar = (Toolbar)findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayShowHomeEnabled(true);

        /*
        mGoogleApiClient = new GoogleApiClient
                .Builder(this)
                .addApi(Places.GEO_DATA_API)
                .addApi(Places.PLACE_DETECTION_API)
                .addConnectionCallbacks(MapPickerActivity.this)
                .addOnConnectionFailedListener(MapPickerActivity.this)
                .build();
        */

        ImageButton imageButton = (ImageButton)findViewById(R.id.closeImageButton);
        imageButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                // same as back button
                finish();
            }
        });

        Intent intent = getIntent();
        if (intent != null) {
            double lat = intent.getDoubleExtra(MainActivity.EXTRA_TAG_LAT, 0);
            double lng = intent.getDoubleExtra(MainActivity.EXTRA_TAG_LNG, 0);

            if (lat != 0 && lng != 0) {
                mLastLatLng = new LatLng(lat, lng);
            }
        }


        setUpMapIfNeeded();
        Button selectButton = (Button) findViewById(R.id.useLocationButton);
        selectButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (mLastLatLng != null) {
                    // todo: pass a bundle of latlng to last thinger
                    Log.i(MainActivity.APP_TAG, "Setting selected lat/lng to " + mLastLatLng.toString());
                        Intent output = new Intent();
                        output.putExtra(MainActivity.EXTRA_TAG_LAT, mLastLatLng.latitude);
                        output.putExtra(MainActivity.EXTRA_TAG_LNG, mLastLatLng.longitude);
                    setResult(RESULT_OK, output);
                    finish();
                }
            }
        });
    }


    @Override
    protected void onResume() {
        super.onResume();
        setUpMapIfNeeded();
    }

    private void setUpMapIfNeeded() {
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        mapFragment.getMapAsync(this);
    }

    @Override
    public void onMapReady(GoogleMap map) {
        // Add a marker in Sydney, Australia, and move the camera.
        mMap = map;

        if (mLastLatLng == null) {
            LatLng winnipeg = new LatLng(49.89151398423802,-97.13876400142908);

            // center on Winnipeg
            mLastLatLng = winnipeg;
        }

        map.animateCamera(CameraUpdateFactory.newLatLngZoom(mLastLatLng, 18.0F));

        requestWithLatLng(mLastLatLng.latitude, mLastLatLng.longitude, getStoredUID(), getApplicationContext());

        mMap.setOnCameraChangeListener(new GoogleMap.OnCameraChangeListener() {
            @Override
            public void onCameraChange(CameraPosition cameraPosition) {
                mMap.clear();
                mMap.addMarker(new MarkerOptions().position(cameraPosition.target).title("Current Location"));

                Location newLocation = new Location("");
                newLocation.setLatitude(cameraPosition.target.latitude);
                newLocation.setLongitude(cameraPosition.target.longitude);

                Location lastLocation = new Location("");
                lastLocation.setLatitude(mLastLatLng.latitude);
                lastLocation.setLongitude(mLastLatLng.longitude);

                mLastLatLng = new LatLng(newLocation.getLatitude(), newLocation.getLongitude());

                // I **could** get the address, but this is okay.
                float distanceInMeters = newLocation.distanceTo(lastLocation);
                if (distanceInMeters > 15) {
                    // save to geocode
                    Log.i(MainActivity.APP_TAG, "Distance: " + distanceInMeters + ", Center position: " + cameraPosition.target.toString());
                    requestWithLatLng(newLocation.getLatitude(), newLocation.getLongitude(), getStoredUID(), getApplicationContext());
                }
            }
        });
    }

    public String getStoredUID() {
        SharedPreferences sharedPref = MapPickerActivity.this.getPreferences(Context.MODE_PRIVATE);
        String storedUid = sharedPref.getString(MainActivity.PREF_TAG_UID,null);
        if (storedUid == null) {
            storedUid = UUID.randomUUID().toString();
            SharedPreferences.Editor editor = sharedPref.edit();
            editor.putString(MainActivity.PREF_TAG_UID, storedUid);
            editor.commit();
        }

        return storedUid;
    }

    public void requestWithLatLng(double lat, double lng, String uid, Context context) {
        // Instantiate the RequestQueue.
        RequestQueue queue = Volley.newRequestQueue(context);

        // handle requests nicer than this... but for now, this will do.
        String url = MainActivity.API_URL_GET_ZONE;
        url += "?" + MainActivity.URL_PARAM_LAT + "=" + Double.toString(lat);
        url += "&" + MainActivity.URL_PARAM_LNG + "=" + Double.toString(lng);
        url += "&" + MainActivity.PREF_TAG_UID + "=" + uid;

        // Request a string response from the provided URL.
        StringRequest stringRequest = new StringRequest(Request.Method.GET, url, new Response.Listener<String>() {
            @Override
            public void onResponse(String response) {
//                ProgressBar progressBar = (ProgressBar) findViewById(R.id.progressBar);
//                progressBar.setVisibility(View.GONE);
                makeSnowZoneFromJSON(response);
            }
        }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.e(MainActivity.APP_TAG, "Error retrieving snow zone info: " + error.getLocalizedMessage());
            }
        });

        queue.add(stringRequest);
    }

    public void makeSnowZoneFromJSON(String jsonString) {
        JSONObject result;
        JSONArray zones;
        JSONObject zone;

        try {
            result = new JSONObject(jsonString);
            zones = result.getJSONArray(MainActivity.JSON_KEY_ROOT);
            zone = zones.getJSONObject(0) ;

            if (zone != null) {
                snowZone = new SnowZone(zone);
                populateFieldsWithSnowZone(snowZone);
            }
        } catch (JSONException e) {
            Log.e(MainActivity.APP_TAG, "Error parsing json: " + e.getLocalizedMessage());
        }
    }

    public void populateFieldsWithSnowZone(SnowZone snowZone) {
        Log.i(MainActivity.APP_TAG, "Zone letter: " + snowZone.snowZoneLetter + ", near Address: " + snowZone.nearAddress);
        TextView nearAddressTextView = (TextView) findViewById(R.id.detectedAddressTextView);
        TextView snowZoneLetterTextView = (TextView) findViewById(R.id.snowZoneLetterTextView);

        if (snowZone.snowZoneLetter.length() > 10) {
            snowZoneLetterTextView.setTextSize(12.0F);
        } else {
            snowZoneLetterTextView.setTextSize(24.0F);
        }

        snowZoneLetterTextView.setText(snowZone.snowZoneLetter);
        nearAddressTextView.setText(snowZone.nearAddress);

    }

    @Override
    public void onMapClick(LatLng latLng) {}

//    @Override
//    protected void onStart() {
//        super.onStart();
//        mGoogleApiClient.connect();
//    }
//
//    @Override
//    protected void onStop() {
//        mGoogleApiClient.disconnect();
//        super.onStop();
//    }


}
