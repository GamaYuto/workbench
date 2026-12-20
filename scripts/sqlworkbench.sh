#!/usr/bin/env bash
# Start SQL Workbench/J in GUI mode

function readlink() {
  case `uname -s` in
    Linux*)
      command readlink -e "$@"
      ;;
    *)
      command readlink "$@"
      ;;
  esac
}

SCRIPT_PATH=$(dirname -- "$(readlink "${BASH_SOURCE[0]}")")
JAVACMD="java"

if [ -x "$SCRIPT_PATH/jre/bin/java" ]
then
  JAVACMD="$SCRIPT_PATH/jre/bin/java"
elif [ -x "$SCRIPT_PATH/jre/Contents/Home/bin/java" ]
then
  # MacOS
  JAVACMD="$SCRIPT_PATH/jre/Contents/Home/bin/java"
elif [ -x "$WORKBENCH_JDK/bin/java" ] && [ -n "${WORKBENCH_JDK}" ]
then
  JAVACMD="$WORKBENCH_JDK/bin/java"
elif [ -x "$JAVA_HOME/jre/bin/java" ] && [ -n "${JAVA_HOME}" ]
then
  JAVACMD="$JAVA_HOME/jre/bin/java"
elif [ -x "$JAVA_HOME/bin/java" ] && [ -n "${JAVA_HOME}" ]
then
  JAVACMD="$JAVA_HOME/bin/java"
fi

cp="$SCRIPT_PATH/sqlworkbench.jar"
cp="$cp:$SCRIPT_PATH/ext/*"

os=`uname -s`

OPTS="--add-opens java.desktop/com.sun.java.swing.plaf.motif=ALL-UNNAMED --add-opens=java.desktop/com.sun.java.swing.plaf.gtk=ALL-UNNAMED"
if [ "$os" = Darwin ];
then
# this would result in a warning on non MacOS systems
  OPTS="$OPTS --add-opens java.desktop/com.apple.laf=ALL-UNNAMED"
fi

# When running in batch mode on a system with no desktop environment installed, the option
#   OPTS="$OPTS -Djava.awt.headless=true"
# might be needed for some combinations of OS and JDK
#
# For MacOS,
#   OPTS="$OPTS -Dapple.awt.brushMetalLook=true"
# might be needed to get a more "native" look and feel
#
# If font rendering is bad, the following option might fix that:
#   OPTS="$OPTS -Dawt.useSystemAAFontSettings=on"
#
extra_automatic_options=""

# This scaling detection is taken from NetBeans Linux launcher
# see https://github.com/apache/netbeans/blob/master/harness/apisupport.harness/release/launchers/app.sh
if [ "$os" = Linux ]; then
  # Java's uiScale does not support fractional scaling but FlatLaf does
  # Making FlatLaf scale to e.g. 1.75 is not as clean as
  # making Java scale by 2 then let FlatLaf scale it back a bit.
  # For a desktop with 175%, the following code will use -Dsun.java2d.uiScale=2 and -Dflatlaf.uiScale=0.875
  xft_dpi="`command xrdb -query 2>/dev/null | grep Xft.dpi | cut -d ':' -f2 | xargs`"
  if [ -z "$GDK_SCALE" ] && [ -z "$J2D_UISCALE" ] && [ -n "$xft_dpi" ] && [ "$xft_dpi" -gt 96 ] && [ "$xft_dpi" -le 192 ]; then
      detected_dpi="$xft_dpi"
  fi

  if [ -z "$xft_dpi" ]; then
      xdpyinfo_dpi="`command xdpyinfo 2>/dev/null | grep 'resolution:.*dots per inch' | cut -d ':' -f2 | cut -d 'x' -f1 | sort -u | xargs`"
      case "$xdpyinfo_dpi" in
          *[!0-9]*) ;;
          "") ;;
          *)
              if [ -z "$GDK_SCALE" ] && [ -z "$J2D_UISCALE" ] && [ "$xdpyinfo_dpi" -gt 96 ] && [ "$xdpyinfo_dpi" -le 192 ]; then
                  detected_dpi="$xdpyinfo_dpi"
              fi
              ;;
      esac
  fi

  if [ -z "$GDK_SCALE" ] && [ -z "$J2D_UISCALE" ] && [ -n "$detected_dpi" ] && [ "$detected_dpi" -gt 96 ] && [ "$detected_dpi" -le 192 ]; then
      extra_automatic_options="-Dsun.java2d.uiScale=2"
      if [ "$detected_dpi" -gt 96 ] && [ "$detected_dpi" -lt 192 ]; then
          scaling_factor=`awk -v dpi="$detected_dpi" 'BEGIN {print dpi / 192}'`
          extra_automatic_options="$extra_automatic_options -Dflatlaf.uiScale=$scaling_factor"
      fi
      echo
  fi
  OPTS="$OPTS $extra_automatic_options"
fi
OPTS="$OPTS $WB_JAVA_OPTIONS"
exec "$JAVACMD" $OPTS \
                -Dvisualvm.display.name=SQLWorkbench/J -cp "$cp" workbench.WbStarter "$@"
