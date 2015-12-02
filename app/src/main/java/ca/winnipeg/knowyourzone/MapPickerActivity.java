package ca.winnipeg.knowyourzone;

import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.Toolbar;
import android.util.Log;
import android.view.View;
import android.widget.Button;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

public class MapPickerActivity extends AppCompatActivity implements OnMapReadyCallback, GoogleMap.OnMapClickListener {

    private GoogleMap mMap; // Might be null if Google Play services APK is not available.
    private LatLng mLastLatLng;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map_picker);

        Toolbar toolbar = (Toolbar)findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayShowHomeEnabled(true);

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

                float distanceInMeters = newLocation.distanceTo(lastLocation);
                if (distanceInMeters > 15) {
                    // save to geocode
                    Log.i(MainActivity.APP_TAG, "Distance: " + distanceInMeters + ", Center position: " + cameraPosition.target.toString());
                }
            }
        });
    }

    @Override
    public void onMapClick(LatLng latLng) {}
}
