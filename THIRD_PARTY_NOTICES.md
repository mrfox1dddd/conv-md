# Third-party notices

## Google Sans

The bundled font files in `app/src/commonMain/composeResources/font/` are
Google Sans, Copyright 2025 The Google Sans Project Authors
(https://github.com/googlefonts/googlesans), licensed under the SIL Open Font
License 1.1. The full license text is in
`app/src/commonMain/composeResources/files/OFL.txt`.

## AndroidSVG

Android builds use AndroidSVG (`com.caverock:androidsvg-aar`) for SVG
rasterization. AndroidSVG is Copyright 2013-2019 Paul LeBeau and is licensed
under the Apache License 2.0.
https://github.com/BigBadaboom/androidsvg

## Apache Batik

Desktop builds use Apache Batik (`org.apache.xmlgraphics:batik-codec`) for SVG
rasterization. Batik is Copyright The Apache Software Foundation and is
licensed under the Apache License 2.0.
https://xmlgraphics.apache.org/batik/

## FFmpeg / FFmpegKit

Android builds use FFmpegKit via
`io.github.jamaismagic.ffmpeg:ffmpeg-kit-main-full-16kb`. FFmpeg and FFmpegKit
are distributed under the GNU Lesser General Public License (LGPL).
Sources and license information:

- https://ffmpeg.org/legal.html
- https://github.com/arthenica/ffmpeg-kit

Desktop builds do not bundle FFmpeg. They use the FFmpeg installation available
in the user's `PATH`, which is licensed separately by its distributor.
