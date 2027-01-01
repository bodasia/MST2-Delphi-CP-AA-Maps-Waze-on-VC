# Cluster map zoom prototype

This host-tested module translates signed MapScale input into CarPlay
changeMapZoomLevel dictionaries. It uses the cp_cf interface from nightfix.
The SD image and production build are unchanged.

Protocol reference: [1mikew's research](https://github.com/1mikew/mst2-altscreen-carplay/blob/main/docs/CLUSTER-ZOOM.md).
This is an independent implementation. The reference leaves phone behavior open.

## Test from this directory

    cc -std=c11 -Wall -Wextra -Werror -pedantic test.c -o /tmp/test-zoom
    /tmp/test-zoom

## Remaining Delphi integration

The current tree has no verified Delphi MapScale event source. Keep factory
navigation handling intact. Pass a copy of each decoded event to zoom_dispatch
on the session worker. Normalize release to zero and sign-extend the step byte.
Use event=0 for periodic ticks. Keep one zeroed state per session and display.
Reset on teardown, display change or loss of visibility. Set visible only while
the cluster shows live CarPlay frames. A negotiated stream is insufficient.

The caller supplies the negotiated cluster UUID and a synchronous submit
callback. The callback must retain the dictionary if it queues asynchronous work.
A return value of 1 means local submission succeeded, 0 means no submission,
and -1 means construction or submission failed. Verify the actual scale on
the cluster with an iPhone before enabling this in any build.

The initial timing assumptions allow four pending steps and one command per
180 ms during a gesture. A hold expires after two seconds without a new gesture.
Check these values on a bench. Verify reversal, missed release, switching to
the factory map, unplugging and reconnecting, and unchanged center display.
