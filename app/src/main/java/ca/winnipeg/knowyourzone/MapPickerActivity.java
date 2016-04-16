package ca.winnipeg.knowyourzone;

import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.Toolbar;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MapPickerActivity extends AppCompatActivity implements OnMapReadyCallback, GoogleMap.OnMapClickListener {

    private GoogleMap mMap; // Might be null if Google Play services APK is not available.
    private LatLng mLastLatLng;
    private Geocoder mGeocoder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map_picker);

        Toolbar toolbar = (Toolbar)findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayShowHomeEnabled(true);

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

    private void geoCode(LatLng latLng) {
        if (mGeocoder == null) {
            mGeocoder = new Geocoder(this, Locale.CANADA);
        }

        try {
            List<Address> addresses = mGeocoder.getFromLocation(mLastLatLng.latitude, mLastLatLng.longitude,1);
            if (addresses.size() > 0) {
                String nearAddress = addresses.get(0).getAddressLine(0);
                TextView nearAddressTextView = (TextView) findViewById(R.id.detectedAddressTextView);
                nearAddressTextView.setText(nearAddress);

                TextView snowZoneLetterTextView = (TextView) findViewById(R.id.snowZoneLetterTextView);
                snowZoneLetterTextView.setTextSize(12.0F);
                snowZoneLetterTextView.setText("Will be provided after tapping \"Use This Location.\"");
            }
        } catch (IOException e) {}
    }

    @Override
    public void onMapReady(GoogleMap map) {
        mMap = map;

        if (mLastLatLng == null) {
            LatLng winnipeg = new LatLng(49.89151398423802,-97.13876400142908);

            // center on Winnipeg
            mLastLatLng = winnipeg;
        }

        map.animateCamera(CameraUpdateFactory.newLatLngZoom(mLastLatLng, 18.0F));
        geoCode(mLastLatLng);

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
                    geoCode(mLastLatLng);
                    Log.i(MainActivity.APP_TAG, "Distance: " + distanceInMeters + ", Center position: " + cameraPosition.target.toString());
                }
            }
        });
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
