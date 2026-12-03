# Feed probe report

Generated 2026-12-03T04:31:15+00:00 by \`tools/probe_feeds.py\`.
This file is **output**, not documentation — do not hand-edit it.

A verdict is an observation at a moment in time from one host on one network.
\`open\` means the feed answered 200 with a body that decoded as GTFS-Realtime and
contained at least one entity. \`dead\` means our URL failed, which is not proof the
agency lacks a feed.

Tally: {"open": 48, "empty": 5, "needs_key": 57, "unreachable": 7, "dead": 2}

## Open — no credential (48)

| City | Agency | Vehicles | First vehicle | Feeds |
|---|---|---|---|---|
| Atlanta | CobbLinc | 13 | 33.91068, -84.46529 | alerts, trip_updates, vehicle_positions |
| Atlanta | Metropolitan Atlanta Rapid Transit Authority (MARTA) | 142 | 33.68975, -84.3154 | trip_updates, vehicle_positions |
| Austin | Capital Metro | 268 | 30.30271, -97.69979 | alerts, trip_updates, vehicle_positions |
| Bay Area | Bay Area Rapid Transit (BART) |  | — | alerts, trip_updates |
| Bay Area | Emery Go-Round | 6 | 37.83452, -122.29305 | alerts, trip_updates, vehicle_positions |
| Bay Area | Mountain View Transportation Management Association (MVgo) | 1 | 37.3663, -121.8987 | alerts, trip_updates, vehicle_positions |
| Boston | Massachusetts Bay Transportation Authority (MBTA) | 319 | 42.30051, -71.11359 | alerts, trip_updates, vehicle_positions |
| Chicago | South Bend Public Transportation Corporation |  | — | alerts, trip_updates, vehicle_positions |
| Cleveland | Greater Cleveland Regional Transit Authority (GCRTA) | 225 | 41.53176, -81.58593 | alerts, trip_updates, vehicle_positions |
| Denver | Regional Transportation District (RTD) | 300 | 40.01661, -105.24905 | alerts, trip_updates, vehicle_positions |
| Denver | Via Mobility | 5 | 40.02715, -105.21263 | alerts, trip_updates, vehicle_positions |
| Edmonton | Edmonton Transit System | 148 | 53.49391, -113.51645 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Beach Cities Transit | 5 | 33.86802, -118.35686 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Big Blue Bus |  | — | alerts, trip_updates, vehicle_positions |
| Los Angeles | Commerce Municipal Bus Lines | 6 | 34.01745, -118.14967 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Montebello Bus Lines | 21 | 34.01215, -118.11768 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Orange County Transportation Authority (OCTA) | 167 | 33.90241, -117.98334 | alerts, trip_updates, vehicle_positions |
| Los Angeles | Pasadena Transit |  | — | alerts, trip_updates |
| Los Angeles | Spirit Bus |  | — | alerts, trip_updates, vehicle_positions |
| Miami | Broward County Transit | 65 | 26.11299, -80.14016 | alerts, trip_updates, vehicle_positions |
| Miami | South Florida Regional Transportation Authority (Tri-Rail) | 1 | 26.62088, -80.06893 | alerts, trip_updates, vehicle_positions |
| Milwaukee | Milwaukee County Transit System (MCTS) | 105 | 43.18545, -88.00742 | alerts, trip_updates, vehicle_positions |
| Minneapolis | Metro Transit | 318 | 45.01251, -93.24739 | alerts, trip_updates, vehicle_positions |
| Minneapolis | University of Minnesota | 4 | 44.97068, -93.24565 | alerts, trip_updates, vehicle_positions |
| New York | Metropolitan Transit Authority (MTA) | 60 | — | alerts, trip_updates, vehicle_positions |
| New York | Nassau Inter-County Express (NICE Bus) |  | — | alerts |
| New York | Staten Island Railway | 6 | — | trip_updates, vehicle_positions |
| Philadelphia | Southeastern Pennsylvania Transportation Authority (SEPTA) | 44 | 40.08294, -74.93389 | alerts, trip_updates, vehicle_positions |
| Phoenix | Valley Metro | 499 | 33.48058, -111.89471 | alerts, trip_updates, vehicle_positions |
| Pittsburgh | Port Authority of Allegheny County | 37 | 40.34016, -80.05872 | alerts, trip_updates, vehicle_positions |
| Portland | Sandy Area Metro | 3 | 45.39698, -122.25863 | alerts, trip_updates, vehicle_positions |
| Portland | South Metro Area Regional Transit (SMART) | 2 | 45.30567, -122.76273 | alerts, trip_updates, vehicle_positions |
| Seattle | Community Transit | 88 | 47.8801, -122.23842 | alerts, trip_updates, vehicle_positions |
| Seattle | Everett Transit | 20 | 48.00572, -122.20055 | alerts, trip_updates, vehicle_positions |
| Seattle | Intercity Transit | 45 | 47.06839, -122.76381 | alerts, trip_updates, vehicle_positions |
| Seattle | King County Metro | 352 | 47.63659, -122.37033 | alerts, trip_updates, vehicle_positions |
| Seattle | Kitsap Transit |  | — | alerts, trip_updates, vehicle_positions |
| St. Louis | Metro St. Louis | 79 | 38.68474, -90.30235 | alerts, trip_updates, vehicle_positions |
| Toronto | Burlington Transit | 10 | 43.36853, -79.76897 | alerts, trip_updates, vehicle_positions |
| Toronto | Durham Region Transit | 42 | 43.80107, -79.15073 | alerts, trip_updates, vehicle_positions |
| Toronto | Hamilton Street Railway | 91 | 43.24578, -79.83911 | alerts, trip_updates, vehicle_positions |
| Toronto | MiWay | 126 | 43.58436, -79.65362 | trip_updates, vehicle_positions |
| Toronto | Toronto Transit Commission (TTC) | 1260 | 43.74685, -79.62202 | vehicle_positions |
| Toronto | York Region Transit | 74 | 43.80907, -79.47523 | trip_updates, vehicle_positions |
| Vancouver | BC Transit (Central Fraser Valley\| Chilliwack\| Agassiz-Harrison \| Hope) | 21 | 49.04631, -122.27356 | alerts, trip_updates, vehicle_positions |
| Vancouver | BC Transit (Squamish) | 3 | 49.77277, -123.15523 | alerts, trip_updates, vehicle_positions |
| Vancouver | BC Transit (Sunshine Coast Transit System) | 4 | 49.47242, -123.7623 | alerts, trip_updates, vehicle_positions |
| Washington | Arlington Transit | 17 | 38.88232, -77.11603 | trip_updates, vehicle_positions |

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
| New York | NY Waterway | empty | alerts:empty_feed; trip_updates:empty_feed; vehicle_positions:empty_feed |
| New York | NYC Ferry | empty | alerts:empty_feed; trip_updates:empty_feed |
| Ottawa | Régie intermunicipale de transport des Collines (Transcollines) | unreachable | trip_updates:unreachable_from_this_host; vehicle_positions:unreachable_from_this_host |
| Portland | C-TRAN | unreachable | trip_updates:unreachable_from_this_host; vehicle_positions:unreachable_from_this_host |
| Seattle | Puget Sound (OneBusAway) | dead | vehicle_positions:http_error |
