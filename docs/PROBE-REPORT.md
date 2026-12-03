# Feed probe report

Generated 2026-12-03T04:18:44+00:00 by \`tools/probe_feeds.py\`.
This file is **output**, not documentation — do not hand-edit it.

A verdict is an observation at a moment in time from one host on one network.
\`open\` means the feed answered 200 with a body that decoded as GTFS-Realtime and
contained at least one entity. \`dead\` means our URL failed, which is not proof the
agency lacks a feed.

Tally: {"open": 47, "empty": 5, "needs_key": 58, "unreachable": 6, "dead": 3}

## Open — no credential (47)

| City | Agency | Vehicles | First vehicle | Feeds |
|---|---|---|---|---|
| Atlanta | Metropolitan Atlanta Rapid Transit Authority (MARTA) | 140 | 33.67556, -84.29514 | trip_updates, vehicle_positions |
| Austin | Capital Metro | 275 | 30.30271, -97.6998 | alerts, trip_updates, vehicle_positions |
| Bay Area | Bay Area Rapid Transit (BART) |  | — | alerts, trip_updates |
| Bay Area | Emery Go-Round | 6 | 37.82932, -122.26631 | alerts, trip_updates, vehicle_positions |
| Bay Area | Mountain View Transportation Management Association (MVgo) | 1 | 37.3663, -121.8987 | alerts, trip_updates, vehicle_positions |
| Boston | Massachusetts Bay Transportation Authority (MBTA) | 328 | 42.4203, -71.1001 | alerts, trip_updates, vehicle_positions |
| Chicago | South Bend Public Transportation Corporation |  | — | alerts, trip_updates, vehicle_positions |
| Cleveland | Greater Cleveland Regional Transit Authority (GCRTA) | 232 | 41.53214, -81.58667 | alerts, trip_updates, vehicle_positions |
| Denver | Regional Transportation District (RTD) | 316 | 40.01659, -105.24903 | alerts, trip_updates, vehicle_positions |
| Denver | Via Mobility | 5 | 40.02713, -105.21259 | alerts, trip_updates, vehicle_positions |
| Edmonton | Edmonton Transit System | 181 | 53.445, -113.55551 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Beach Cities Transit | 5 | 33.86802, -118.35686 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Big Blue Bus |  | — | alerts, trip_updates, vehicle_positions |
| Los Angeles | Commerce Municipal Bus Lines | 6 | 34.01744, -118.14966 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Montebello Bus Lines | 28 | 33.99787, -118.07563 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Orange County Transportation Authority (OCTA) | 168 | 33.75067, -117.86896 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Pasadena Transit |  | — | alerts, trip_updates |
| Los Angeles | Spirit Bus | 2 | 34.08727, -118.05322 | alerts, trip_updates, vehicle_positions |
| Miami | Broward County Transit | 73 | 26.11767, -80.1403 | alerts, trip_updates, vehicle_positions |
| Miami | South Florida Regional Transportation Authority (Tri-Rail) | 1 | 26.49789, -80.08006 | alerts, trip_updates, vehicle_positions |
| Milwaukee | Milwaukee County Transit System (MCTS) | 108 | 43.18624, -88.0066 | alerts, trip_updates, vehicle_positions |
| Minneapolis | Metro Transit | 326 | 44.97441, -93.27428 | alerts, trip_updates, vehicle_positions |
| Minneapolis | University of Minnesota | 4 | 44.98453, -93.1861 | alerts, trip_updates, vehicle_positions |
| New York | Metropolitan Transit Authority (MTA) | 57 | — | alerts, trip_updates, vehicle_positions |
| New York | Nassau Inter-County Express (NICE Bus) |  | — | alerts |
| New York | Staten Island Railway | 7 | — | trip_updates, vehicle_positions |
| Philadelphia | Southeastern Pennsylvania Transportation Authority (SEPTA) | 43 | 40.14184, -74.81533 | alerts, trip_updates, vehicle_positions |
| Phoenix | Valley Metro | 530 | 33.48033, -111.91367 | alerts, trip_updates, vehicle_positions |
| Pittsburgh | Port Authority of Allegheny County | 38 | 40.33747, -80.05589 | alerts, trip_updates, vehicle_positions |
| Portland | Sandy Area Metro | 4 | 45.40209, -122.29652 | alerts, trip_updates, vehicle_positions |
| Portland | South Metro Area Regional Transit (SMART) | 5 | 45.33546, -122.76264 | alerts, trip_updates, vehicle_positions |
| Seattle | Community Transit | 85 | 47.78425, -122.34296 | alerts, trip_updates, vehicle_positions |
| Seattle | Everett Transit | 22 | 48.00573, -122.20055 | alerts, trip_updates, vehicle_positions |
| Seattle | Intercity Transit | 47 | 47.07957, -122.78043 | alerts, trip_updates, vehicle_positions |
| Seattle | King County Metro | 366 | 47.64475, -122.37016 | alerts, trip_updates, vehicle_positions |
| Seattle | Kitsap Transit |  | — | alerts, trip_updates, vehicle_positions |
| St. Louis | Metro St. Louis | 73 | 38.63169, -90.31232 | alerts, trip_updates, vehicle_positions |
| Toronto | Burlington Transit | 11 | 43.37902, -79.75987 | alerts, trip_updates, vehicle_positions |
| Toronto | Durham Region Transit | 47 | 43.84322, -79.0391 | alerts, trip_updates, vehicle_positions |
| Toronto | Hamilton Street Railway | 93 | 43.22239, -79.78062 | alerts, trip_updates, vehicle_positions |
| Toronto | MiWay | 134 | 43.5658, -79.69893 | trip_updates, vehicle_positions |
| Toronto | Toronto Transit Commission (TTC) | 1296 | 43.73227, -79.6139 | vehicle_positions |
| Toronto | York Region Transit | 79 | 43.75748, -79.4648 | trip_updates, vehicle_positions |
| Vancouver | BC Transit (Central Fraser Valley\| Chilliwack\| Agassiz-Harrison \| Hope) | 23 | 49.04633, -122.35619 | alerts, trip_updates, vehicle_positions |
| Vancouver | BC Transit (Squamish) | 3 | 49.73505, -123.13154 | alerts, trip_updates, vehicle_positions |
| Vancouver | BC Transit (Sunshine Coast Transit System) | 5 | 49.47535, -123.79952 | alerts, trip_updates, vehicle_positions |
| Washington | Arlington Transit | 21 | 38.85397, -77.08064 | trip_updates, vehicle_positions |

## Credentialed (58)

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
| Washington | Virginia Railway Express | gtfs-rt | none |  |
| Washington | Washington Metropolitan Area Transit Authority (WMATA) | gtfs-rt | query_key | https://developer.wmata.com/signup/ |

## Failed or suspect (14)

| City | Agency | Verdict | Detail |
|---|---|---|---|
| Baltimore | Cecil Transit | empty | alerts:empty_feed; trip_updates:empty_feed; vehicle_positions:empty_feed |
| Baltimore | Maryland Transit Administration | empty | trip_updates:empty_feed; vehicle_positions:empty_feed |
| Calgary | Calgary Transit | unreachable | alerts:unreachable_from_this_host; trip_updates:unreachable_from_this_host; vehicle_positi |
| Columbus | Central Ohio Transit Authority | unreachable | alerts:unreachable_from_this_host; trip_updates:unreachable_from_this_host; vehicle_positi |
| Dallas | Denton County Transportation Authority | unreachable | trip_updates:unreachable_from_this_host; vehicle_positions:unreachable_from_this_host |
| Los Angeles | Foothill Transit | unreachable | alerts:unreachable_from_this_host; trip_updates:unreachable_from_this_host; vehicle_positi |
| Los Angeles | Thousand Oaks Transit | empty | alerts:empty_feed |
| Minneapolis | Minnesota Valley Transit Authority | dead | vehicle_positions:http_error |
| Nashville | Nashville MTA WeGo Public Transit | unreachable | alerts:unreachable_from_this_host; trip_updates:unreachable_from_this_host; vehicle_positi |
| New York | CobbLinc | dead | alerts:not_gtfs_rt; trip_updates:not_gtfs_rt; vehicle_positions:not_gtfs_rt |
| New York | NY Waterway | empty | alerts:empty_feed; trip_updates:empty_feed; vehicle_positions:empty_feed |
| New York | NYC Ferry | empty | alerts:empty_feed; trip_updates:empty_feed |
| Ottawa | Régie intermunicipale de transport des Collines (Transcollines) | unreachable | trip_updates:unreachable_from_this_host; vehicle_positions:unreachable_from_this_host |
| Portland | C-TRAN | dead | trip_updates:http_error; vehicle_positions:http_error |
