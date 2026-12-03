# Feed probe report

Generated 2026-12-03T04:14:21+00:00 by \`tools/probe_feeds.py\`.
This file is **output**, not documentation — do not hand-edit it.

A verdict is an observation at a moment in time from one host on one network.
\`open\` means the feed answered 200 with a body that decoded as GTFS-Realtime and
contained at least one entity. \`dead\` means our URL failed, which is not proof the
agency lacks a feed.

Tally: {"open": 39, "dead": 23, "needs_key": 57}

## Open — no credential (39)

| City | Agency | Vehicles | First vehicle | Feeds |
|---|---|---|---|---|
| Atlanta | Metropolitan Atlanta Rapid Transit Authority (MARTA) | 141 | 33.67557, -84.29516 | trip_updates, vehicle_positions |
| Austin | Capital Metro | 276 | 30.30271, -97.69981 | alerts, trip_updates, vehicle_positions |
| Bay Area | Emery Go-Round | 6 | 37.83079, -122.27507 | alerts, trip_updates, vehicle_positions |
| Bay Area | Mountain View Transportation Management Association (MVgo) | 1 | 37.3663, -121.8987 | alerts, trip_updates, vehicle_positions |
| Boston | Massachusetts Bay Transportation Authority (MBTA) | 332 | 42.42476, -71.08866 | alerts, trip_updates, vehicle_positions |
| Chicago | South Bend Public Transportation Corporation |  | — | alerts, trip_updates, vehicle_positions |
| Cleveland | Greater Cleveland Regional Transit Authority (GCRTA) | 233 | 41.53166, -81.58625 | alerts, trip_updates, vehicle_positions |
| Denver | Regional Transportation District (RTD) | 314 | 40.0166, -105.24904 | alerts, trip_updates, vehicle_positions |
| Denver | Via Mobility | 5 | 40.02713, -105.21262 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Beach Cities Transit | 5 | 33.86802, -118.35686 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Commerce Municipal Bus Lines | 7 | 34.01743, -118.14968 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Montebello Bus Lines | 29 | 33.98785, -118.06087 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Orange County Transportation Authority (OCTA) |  | — | alerts, trip_updates, vehicle_positions |
| Los Angeles | Spirit Bus | 2 | 34.08726, -118.05322 | alerts, trip_updates, vehicle_positions |
| Miami | Broward County Transit | 75 | 26.09707, -80.1366 | alerts, trip_updates, vehicle_positions |
| Miami | South Florida Regional Transportation Authority (Tri-Rail) | 1 | 26.45401, -80.09093 | alerts, trip_updates, vehicle_positions |
| Milwaukee | Milwaukee County Transit System (MCTS) | 109 | 43.17122, -88.00445 | alerts, trip_updates, vehicle_positions |
| Minneapolis | Metro Transit | 338 | 44.97808, -93.27129 | alerts, trip_updates, vehicle_positions |
| Minneapolis | University of Minnesota | 5 | 44.98453, -93.1861 | alerts, trip_updates, vehicle_positions |
| New York | Metropolitan Transit Authority (MTA) | 57 | — | alerts, trip_updates, vehicle_positions |
| New York | Staten Island Railway | 8 | — | trip_updates, vehicle_positions |
| Philadelphia | Southeastern Pennsylvania Transportation Authority (SEPTA) | 45 | 40.20052, -74.77729 | alerts, trip_updates, vehicle_positions |
| Phoenix | Valley Metro | 539 | 33.48023, -111.93408 | alerts, trip_updates, vehicle_positions |
| Portland | Sandy Area Metro | 4 | 45.40214, -122.29642 | alerts, trip_updates, vehicle_positions |
| Portland | South Metro Area Regional Transit (SMART) | 5 | 45.36206, -122.76102 | alerts, trip_updates, vehicle_positions |
| Seattle | Community Transit | 86 | 47.80692, -122.32665 | alerts, trip_updates, vehicle_positions |
| Seattle | Everett Transit | 22 | 48.00605, -122.20008 | alerts, trip_updates, vehicle_positions |
| Seattle | Intercity Transit | 48 | 47.07364, -122.77535 | alerts, trip_updates, vehicle_positions |
| Seattle | King County Metro | 360 | 47.64475, -122.37016 | alerts, trip_updates, vehicle_positions |
| Seattle | Kitsap Transit |  | — | alerts, trip_updates, vehicle_positions |
| St. Louis | Metro St. Louis | 82 | 38.63614, -90.31833 | alerts, trip_updates, vehicle_positions |
| Toronto | Durham Region Transit | 48 | 43.84322, -79.0391 | alerts, trip_updates, vehicle_positions |
| Toronto | Hamilton Street Railway | 93 | 43.21917, -79.76741 | alerts, trip_updates, vehicle_positions |
| Toronto | MiWay | 135 | 43.55764, -79.70426 | trip_updates, vehicle_positions |
| Toronto | Toronto Transit Commission (TTC) | 1313 | 43.72882, -79.60516 | vehicle_positions |
| Vancouver | BC Transit (Central Fraser Valley\| Chilliwack\| Agassiz-Harrison \| Hope) | 23 | 49.04633, -122.35619 | alerts, trip_updates, vehicle_positions |
| Vancouver | BC Transit (Squamish) | 3 | 49.72559, -123.14151 | alerts, trip_updates, vehicle_positions |
| Vancouver | BC Transit (Sunshine Coast Transit System) | 5 | 49.47071, -123.76304 | alerts, trip_updates, vehicle_positions |
| Washington | Arlington Transit | 21 | 38.85397, -77.08064 | trip_updates, vehicle_positions |

## Credentialed (57)

| City | Agency | Protocol | Auth | Signup |
|---|---|---|---|---|
| Baltimore | Maryland Transit Administration (MTA) Light Rail | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Baltimore | Maryland Transit Administration (MTA) Local Bus | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Baltimore | Maryland Transit Administration (MTA) Metro | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Baltimore | Regional Transportation Agency of Central Maryland (RTA) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Bay Area | Alameda-Contra Costa Transit District (AC Transit) | gtfs-rt | query_key | https://api.actransit.org/transit/Account/Register |
| Bay Area | Caltrain | gtfs-rt | query_key | https://511.org/open-data/token |
| Bay Area | San Francisco Bay Ferry | gtfs-rt | header_key | https://goswift.ly/api-key |
| Bay Area | San Francisco Municipal Transportation Agency (SFMTA - Muni) | gtfs-rt | query_key | https://511.org/open-data/token |
| Bay Area | Santa Clara Valley Transportation Authority (VTA) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Bay Area | Sonoma-Marin Area Rail Transit (SMART) | gtfs-rt | query_key | https://511.org/open-data/token |
| Bay Area | Tri Delta Transit | gtfs-rt | query_key | https://511.org/open-data/token |
| Bay Area | VINE Transit | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Boston | Merrimack Valley Regional Transit Authority (MVRTA) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Chicago | CTA Bus | bustime | query_key | https://www.transitchicago.com/developers/bustracker/ |
| Chicago | CTA Train Tracker | ttpositions | query_key | https://www.transitchicago.com/developers/traintrackerapply/ |
| Chicago | Metra | gtfs-rt | query_key | https://metra.com/developers |
| Detroit | Qline Detroit | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Detroit | Suburban Mobility Authority for Regional Transit (SMART) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Honolulu | TheBus | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Kansas City | Kansas City Area Transportation Authority (KCATA) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Las Vegas | Regional Transportation Commission of Southern Nevada (RTC) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Los Angeles | LA Metro | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Los Angeles | MetroLink | gtfs-rt | header_key | https://metrolinktrains.com/about/gtfs/gtfs-rt-access/ |
| Miami | Miami Dade Transit | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Montréal | Exo Chambly-Richelieu-Carignan | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Haut-Saint-Laurent | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo L'Assomption | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo La Presqu'île | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Laurentides | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Le Richelain et Roussillon | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Sorel-Varennes | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Sud-ouest | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Terrebonne-Mascouche | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Vallée du Richelieu | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo Ville de Sainte-Julie | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | Exo | gtfs-rt | query_key | https://exo.quebec/fr/a-propos/donnees-ouvertes/FormulaireDemandeAcces |
| Montréal | STM | gtfs-rt | header_key | https://portail.developpeurs.stm.info/apihub/#/ |
| New York | MTA Bus Time (SIRI) | siri | query_key | https://bustime.mta.info/wiki/Developers/Index |
| Pittsburgh | Pittsburgh Regional Transit (TrueTime) | bustime | query_key | https://truetime.portauthority.org/bustime/home.jsp |
| Portland | Sunset Empire Transportation District | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Portland | Tillamook County Transportation District | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Portland | TriMet | gtfs-rt | query_key | https://developer.trimet.org/GTFS.shtml |
| Portland | Washington Park Shuttle | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Sacramento | Nevada County Connects (Gold Country Stage) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Sacramento | San Joaquin Regional Transit District (RTD) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| San Diego | North County Transit District (NCTD) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Seattle | City of Seattle - Streetcar | gtfs-rt | query_key | https://www.soundtransit.org/help-contacts/business-information/open-t |
| Seattle | Pierce Transit | gtfs-rt | query_key | https://www.soundtransit.org/help-contacts/business-information/open-t |
| Seattle | Puget Sound (OneBusAway) | onebusaway | query_key | https://developer.onebusaway.org/ |
| Seattle | Seattle Children's Hospital Shuttle | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Seattle | Sound Transit | gtfs-rt | query_key | https://www.soundtransit.org/help-contacts/business-information/open-t |
| Seattle | Washington State Ferries | gtfs-rt | query_key | https://www.soundtransit.org/help-contacts/business-information/open-t |
| Vancouver | TransLink Vancouver | gtfs-rt | query_key | https://www.translink.ca/about-us/doing-business-with-translink/app-de |
| Washington | Alexandria Transit Company (DASH) | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Washington | DC Streetcar | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Washington | Maryland Transit Administration (MTA) Commuter Bus | gtfs-rt | header_key | https://goswift.ly/realtime-api-key |
| Washington | Washington Metropolitan Area Transit Authority (WMATA) | gtfs-rt | query_key | https://developer.wmata.com/signup/ |

## Failed or suspect (23)

| City | Agency | Verdict | Detail |
|---|---|---|---|
| Baltimore | Cecil Transit | dead | alerts:empty_feed; trip_updates:empty_feed; vehicle_positions:empty_feed |
| Baltimore | Maryland Transit Administration | dead | trip_updates:empty_feed; vehicle_positions:empty_feed |
| Bay Area | Bay Area Rapid Transit (BART) | dead | alerts:http_error; trip_updates:http_error |
| Calgary | Calgary Transit | dead | alerts:http_error; trip_updates:http_error; vehicle_positions:http_error |
| Columbus | Central Ohio Transit Authority | dead | alerts:http_error; trip_updates:http_error; vehicle_positions:http_error |
| Dallas | Denton County Transportation Authority | dead | trip_updates:http_error; vehicle_positions:http_error |
| Edmonton | Edmonton Transit System | dead | alerts:http_error; trip_updates:http_error; vehicle_positions:http_error |
| Los Angeles | Big Blue Bus | dead | alerts:http_error; trip_updates:http_error; vehicle_positions:http_error |
| Los Angeles | Foothill Transit | dead | alerts:error:URLError:<urlopen error Tunnel connection failed: 400 Bad Request>; trip_upda |
| Los Angeles | Pasadena Transit | dead | alerts:http_error; trip_updates:http_error |
| Los Angeles | Thousand Oaks Transit | dead | alerts:http_error |
| Minneapolis | Minnesota Valley Transit Authority | dead | vehicle_positions:http_error |
| Nashville | Nashville MTA WeGo Public Transit | dead | alerts:http_error; trip_updates:http_error; vehicle_positions:http_error |
| New York | CobbLinc | dead | alerts:not_gtfs_rt; trip_updates:not_gtfs_rt; vehicle_positions:not_gtfs_rt |
| New York | NY Waterway | dead | alerts:empty_feed; trip_updates:empty_feed; vehicle_positions:empty_feed |
| New York | NYC Ferry | dead | alerts:http_error; trip_updates:http_error |
| New York | Nassau Inter-County Express (NICE Bus) | dead | alerts:http_error |
| Ottawa | Régie intermunicipale de transport des Collines (Transcollines) | dead | trip_updates:http_error; vehicle_positions:http_error |
| Pittsburgh | Port Authority of Allegheny County | dead | alerts:http_error; trip_updates:http_error; vehicle_positions:http_error |
| Portland | C-TRAN | dead | trip_updates:http_error; vehicle_positions:http_error |
| Toronto | Burlington Transit | dead | alerts:http_error; trip_updates:http_error; vehicle_positions:http_error |
| Toronto | York Region Transit | dead | trip_updates:http_error; vehicle_positions:http_error |
| Washington | Virginia Railway Express | dead | trip_updates:http_error; vehicle_positions:http_error |
