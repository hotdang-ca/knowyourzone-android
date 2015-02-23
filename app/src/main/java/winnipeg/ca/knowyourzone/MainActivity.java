package winnipeg.ca.knowyourzone;

import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.support.v7.app.ActionBarActivity;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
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
            case R.id.action_refresh:
                // refresh
                searchForZone();
                return true;
            case R.id.action_share:
                // share
                shareResult();
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    public void shareResult() {
        TextView txtZoneLetter = (TextView) findViewById(R.id.txtZoneLetter);
        String zoneString = txtZoneLetter.getText().toString();
        if (zoneString.length() > 0) {
            // we have a valid zone letter
            Intent sendIntent = new Intent();
            sendIntent.setAction(Intent.ACTION_SEND);
            sendIntent.putExtra(Intent.EXTRA_TEXT, "I found my Winnipeg Snow Zone Letter: " + zoneString);
            sendIntent.setType("text/plain");
            startActivity(sendIntent);
        } else {
            Toast.makeText(getApplicationContext(), "No valid zone letter found yet.", Toast.LENGTH_LONG).show();
            Log.e("App", "No valid zone letter found yet.");
        }
    }
    public void searchForZone() {
        // reset UI
        TextView txtZoneLetter = (TextView) findViewById(R.id.txtZoneLetter);
        EditText txtOtherZoneData = (EditText) findViewById(R.id.txtOtherZoneData);
        txtZoneLetter.setText("");
        txtOtherZoneData.setText("");

        ProgressBar progressBar = (ProgressBar) findViewById(R.id.progressBar);
        progressBar.setVisibility(View.VISIBLE);
        Button btnTap = (Button) findViewById(R.id.btnGetZone);
        btnTap.setVisibility(View.GONE);

        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        LocationListener locationListener = new ZoneLocationListener();
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000, 10, locationListener);
    }

    public void initUi() {
        // set up button
        final Button btnGetZone = (Button)findViewById(R.id.btnGetZone);
        btnGetZone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                searchForZone();
            }
        });

        ProgressBar progressBar = (ProgressBar) findViewById(R.id.progressBar);
        progressBar.setVisibility(View.GONE);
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
                ProgressBar progressBar = (ProgressBar) findViewById(R.id.progressBar);
                progressBar.setVisibility(View.GONE);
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
            String otherData = "";

            otherData = "Electoral Ward:\n  "
                    + zone.get("electoralZone").toString()
                    + "\n\n"
                    + "Waste Collection:\n  "
                    + zone.get("garbageDay").toString()
                    + "\n\n"
                    + "Councillor Contact:\n  "
                    + zone.get("councillor").toString()
                    + "\n  "
                    + zone.get("councillorLink").toString()
                    + "\n\n"
                    + "Parking Zone:\n  "
                    + zone.get("parkingZone").toString()
                    + "\n\n"
                    + "Insect Management Zone:\n  "
                    + zone.get("insectMgmt").toString();
            displayOtherZoneData(otherData);

        } catch (JSONException e) {
            Log.e("App", "Error parsing json.");
        }
    }

    private class ZoneLocationListener implements LocationListener {
        @Override
        public void onLocationChanged(Location loc) {
            Toast.makeText(getApplicationContext(), "Location Found!", Toast.LENGTH_SHORT).show();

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
