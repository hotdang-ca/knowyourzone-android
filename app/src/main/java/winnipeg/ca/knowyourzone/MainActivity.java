package winnipeg.ca.knowyourzone;

import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.support.v7.app.ActionBarActivity;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;


public class MainActivity extends ActionBarActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initUi();
    }

    public void initUi() {
        // set up button
        final Button btnGetZone = (Button)findViewById(R.id.btnGetZone);
        btnGetZone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
                LocationListener locationListener = new ZoneLocationListener();
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000, 10, locationListener);
            }
        });
        // set up text field to receive data
    }

    public void requestWithLatLng(String lat, String lng, Context context) {
        // Instantiate the RequestQueue.
        RequestQueue queue = Volley.newRequestQueue(context);
        String url ="http://direct.hotdang.ca/comps/cis/cisproxy_getter.php?";
        // handle requests nicer than this... but for now, this will do.
        url += "lat=" + lat;
        url += "&lon=" + lng;

        // Request a string response from the provided URL.
        StringRequest stringRequest = new StringRequest(Request.Method.GET, url, new Response.Listener<String>() {
            @Override
            public void onResponse(String response) {
                populateFieldsWithJsonString(response);
            }
        }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                // error
            }
        });

        queue.add(stringRequest);
    }

    public void displayZoneLetter(String zoneLetter) {
        final TextView txtZoneLetter = (TextView)findViewById(R.id.txtZoneLetter);
        txtZoneLetter.setText(zoneLetter);
    }

    public void displayOtherZoneData(String otherZoneData) {
        final EditText txtResult = (EditText)findViewById(R.id.txtOtherZoneData);
        txtResult.setText(otherZoneData);
    }

    public void populateFieldsWithJsonString(String jsonString) {
        JSONObject result;
        JSONArray zones;
        JSONObject zone;

        try {
            result = new JSONObject(jsonString);
            zones = result.getJSONArray("zone");
            zone = zones.getJSONObject(0) ;

            if (zone != null) {
                displayZoneLetter( (zone.get("snowZone").toString()) );
            }

            // also, other zone data
            displayOtherZoneData(jsonString);

        } catch (JSONException e) {
            Log.e("App", "Error parsing json.");
        }
    }

    private class ZoneLocationListener implements LocationListener {
        @Override
        public void onLocationChanged(Location loc) {
            Toast.makeText(getApplicationContext(), "Location changed", Toast.LENGTH_SHORT).show();

            String longitude = String.valueOf(loc.getLongitude());
            String latitude = String.valueOf(loc.getLatitude());
            requestWithLatLng(latitude, longitude, getApplicationContext());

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
