package org.smartregister.chw.mothermentor.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.smartregister.chw.mothermentor.util.Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLLMENT;
import static org.smartregister.chw.mothermentor.util.Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLLMENT_FORM;
import static org.smartregister.chw.mothermentor.util.Constants.EVENT_TYPE.MOTHER_MENTOR_ENROLL_IIT;

import android.app.Application;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.smartregister.chw.mothermentor.MotherMentorLibrary;
import org.smartregister.chw.mothermentor.dao.MotherMentorDao;
import org.smartregister.clientandeventmodel.Event;
import org.smartregister.repository.AllSharedPreferences;
import org.smartregister.repository.BaseRepository;
import org.smartregister.repository.Repository;
import org.smartregister.sync.ClientProcessorForJava;
import org.smartregister.sync.helper.ECSyncHelper;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, manifest = Config.NONE)
public class MotherMentorEnrollmentGuardTest {
    private static final String MOTHER = "synthetic-mother";
    private static final String PMTCT = Constants.TABLES.MOTHERMENTOR_ENROLLMENT;
    private static final String IIT = Constants.TABLES.MOTHERMENTOR_ENROLL_IIT;

    private SQLiteDatabase data;
    private net.zetetic.database.sqlcipher.SQLiteDatabase db;
    private final AllSharedPreferences preferences = mock(AllSharedPreferences.class);

    @Before
    public void setUp() {
        data = SQLiteDatabase.create(null);
        for (String table : new String[] {PMTCT, IIT}) {
            data.execSQL("CREATE TABLE " + table + " (base_entity_id TEXT PRIMARY KEY, is_closed INTEGER)");
        }
        data.execSQL("CREATE TABLE event (baseEntityId TEXT, eventType TEXT, "
                + "formSubmissionId TEXT, syncStatus TEXT)");
        db = mock(net.zetetic.database.sqlcipher.SQLiteDatabase.class);
        when(db.rawQuery(anyString(), any(String[].class)))
                .thenAnswer(call -> data.rawQuery(call.getArgument(0), call.getArgument(1)));
        doAnswer(call -> { data.beginTransaction(); return null; }).when(db).beginTransaction();
        doAnswer(call -> { data.setTransactionSuccessful(); return null; })
                .when(db).setTransactionSuccessful();
        doAnswer(call -> { data.endTransaction(); return null; }).when(db).endTransaction();
    }

    @After
    public void tearDown() {
        data.close();
    }

    @Test
    public void openPmtctAndIitRejectTheirOwnSubmissionsBeforeWritingEvents() throws Exception {
        data.execSQL("INSERT INTO " + PMTCT + " VALUES (?, 0)", new Object[] {MOTHER});
        assertTrue(MotherMentorDao.hasOpenEnrollment(db, MOTHER, MOTHER_MENTOR_ENROLLMENT));
        assertFalse(MotherMentorDao.hasOpenEnrollment(db, MOTHER, MOTHER_MENTOR_ENROLL_IIT));
        data.execSQL("INSERT INTO " + IIT + " VALUES (?, 0)", new Object[] {MOTHER});

        withSavePath(() -> {
            assertThrows(MotherMentorUtil.DuplicateEnrollmentException.class,
                    () -> save(MOTHER_MENTOR_ENROLLMENT_FORM, "duplicate-pmtct"));
            assertThrows(MotherMentorUtil.DuplicateEnrollmentException.class,
                    () -> save(MOTHER_MENTOR_ENROLL_IIT, "duplicate-iit"));
        });

        assertEquals(0, DatabaseUtils.queryNumEntries(data, "event"));
    }

    @Test
    public void closedPmtctAllowsNewSubmissionAndPendingEventBlocksAnotherSave() throws Exception {
        data.execSQL("INSERT INTO " + PMTCT + " VALUES (?, 1)", new Object[] {MOTHER});
        data.execSQL("INSERT INTO event VALUES (?, ?, 'closed-pmtct', ?)",
                new Object[] {MOTHER, MOTHER_MENTOR_ENROLLMENT_FORM, BaseRepository.TYPE_Synced});
        assertFalse(MotherMentorDao.hasOpenEnrollment(db, MOTHER, MOTHER_MENTOR_ENROLLMENT));

        withSavePath(() -> {
            save(MOTHER_MENTOR_ENROLLMENT_FORM, "new-pmtct");
            assertThrows(MotherMentorUtil.DuplicateEnrollmentException.class,
                    () -> save(MOTHER_MENTOR_ENROLLMENT, "duplicate-pmtct"));
            save(MOTHER_MENTOR_ENROLL_IIT, "new-iit");
            assertThrows(MotherMentorUtil.DuplicateEnrollmentException.class,
                    () -> save(MOTHER_MENTOR_ENROLL_IIT, "duplicate-iit"));
        });

        assertEquals(3, DatabaseUtils.queryNumEntries(data, "event"));
        assertEquals(1, DatabaseUtils.queryNumEntries(data, "event",
                "formSubmissionId = ? AND syncStatus = ?", new String[] {
                    "closed-pmtct", BaseRepository.TYPE_Synced}));
    }

    private void save(String eventType, String submissionId) throws Exception {
        Event event = new Event();
        event.setBaseEntityId(MOTHER);
        event.setEventType(eventType);
        event.setFormSubmissionId(submissionId);
        MotherMentorUtil.processEvent(preferences, event);
    }

    private void withSavePath(EnrollmentChecks checks) throws Exception {
        MotherMentorLibrary library = mock(MotherMentorLibrary.class);
        Repository repository = mock(Repository.class);
        ECSyncHelper syncHelper = mock(ECSyncHelper.class);
        when(library.getRepository()).thenReturn(repository);
        when(library.getEcSyncHelper()).thenReturn(syncHelper);
        when(library.getClientProcessorForJava()).thenReturn(mock(ClientProcessorForJava.class));
        when(repository.getWritableDatabase()).thenReturn(db);
        doAnswer(call -> {
            JSONObject event = call.getArgument(1);
            data.execSQL("INSERT INTO event VALUES (?, ?, ?, ?)", new Object[] {
                    call.getArgument(0), event.getString("eventType"),
                    event.getString("formSubmissionId"), call.getArgument(2)});
            return null;
        }).when(syncHelper).addEvent(anyString(), any(JSONObject.class), anyString());
        MotherMentorLibrary previous = ReflectionHelpers.getStaticField(MotherMentorLibrary.class, "instance");
        ReflectionHelpers.setStaticField(MotherMentorLibrary.class, "instance", library);
        try {
            checks.run();
        } finally {
            ReflectionHelpers.setStaticField(MotherMentorLibrary.class, "instance", previous);
        }
    }

    private interface EnrollmentChecks {
        void run() throws Exception;
    }
}
